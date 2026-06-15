package com.minecraft.world;

import com.minecraft.block.Block;
import com.minecraft.util.Direction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A faithful-in-spirit redstone simulation. Runs once per redstone tick (every
 * two game ticks) over the loaded components:
 *
 * <ul>
 *   <li>Wire ("dust") carries a signal strength 0-15, losing one level per
 *       block, recomputed by a multi-source breadth-first relaxation.</li>
 *   <li>Sources: a block of redstone, a lever that is on, a pressed stone
 *       button, and a lit redstone torch all emit 15. A normal solid block is
 *       "strongly powered" (and so feeds dust 15) when a torch stands beneath
 *       it.</li>
 *   <li>A redstone torch inverts its support block: it turns off when the
 *       block it stands on is powered, and back on otherwise — with the
 *       classic one-redstone-tick delay, which makes torch towers oscillate.
 *       </li>
 *   <li>A redstone lamp lights while it receives power.</li>
 * </ul>
 *
 * <p>Geometry is simplified to full cubes (the renderer has no sub-block
 * meshes yet), and wire is undirected, so dust weakly powers every orthogonally
 * adjacent block. The signal logic itself matches Beta behaviour.</p>
 */
public class RedstoneEngine {

    public static final int MAX_POWER = 15;
    /** Redstone ticks a stone button stays pressed (≈1s at 2 game ticks each). */
    public static final int BUTTON_TICKS = 10;

    private static final Direction[] DIRS = Direction.values();

    public void tick(World world) {
        List<int[]> wires = new ArrayList<>();
        List<int[]> torches = new ArrayList<>();
        List<int[]> lamps = new ArrayList<>();
        List<int[]> buttons = new ArrayList<>();
        List<int[]> commandBlocks = new ArrayList<>();

        for (int[] p : world.redstonePositions()) {
            int id = world.getBlockId(p[0], p[1], p[2]);
            if (!BlockRegistry.isRedstoneComponent(id)) {
                world.forgetRedstone(p[0], p[1], p[2]);
                continue;
            }
            switch (id) {
                case BlockRegistry.REDSTONE_WIRE -> wires.add(p);
                case BlockRegistry.REDSTONE_TORCH, BlockRegistry.REDSTONE_TORCH_OFF -> torches.add(p);
                case BlockRegistry.REDSTONE_LAMP, BlockRegistry.REDSTONE_LAMP_LIT -> lamps.add(p);
                case BlockRegistry.STONE_BUTTON -> buttons.add(p);
                case BlockRegistry.COMMAND_BLOCK -> commandBlocks.add(p);
                default -> {
                }
            }
        }

        // Count down pressed buttons.
        for (int[] b : buttons) {
            int m = world.getMeta(b[0], b[1], b[2]);
            if (m > 0) {
                world.setMeta(b[0], b[1], b[2], m - 1);
            }
        }

        // Recompute wire signal strengths and store them in metadata.
        Map<Long, Integer> power = computeWirePower(world, wires);
        for (int[] w : wires) {
            int p = power.getOrDefault(key(w[0], w[1], w[2]), 0);
            if (world.getMeta(w[0], w[1], w[2]) != p) {
                world.setMeta(w[0], w[1], w[2], p);
            }
        }

        // Torches invert their support block; compute all, then apply together
        // so they react to the previous tick's state (one-tick delay).
        boolean[] nextLit = new boolean[torches.size()];
        for (int i = 0; i < torches.size(); i++) {
            int[] t = torches.get(i);
            nextLit[i] = !blockPowered(world, t[0], t[1] - 1, t[2]);
        }
        for (int i = 0; i < torches.size(); i++) {
            int[] t = torches.get(i);
            int id = world.getBlockId(t[0], t[1], t[2]);
            boolean lit = id == BlockRegistry.REDSTONE_TORCH;
            if (lit != nextLit[i]) {
                world.setBlock(t[0], t[1], t[2],
                        nextLit[i] ? BlockRegistry.REDSTONE_TORCH : BlockRegistry.REDSTONE_TORCH_OFF);
            }
        }

        // Lamps follow whether they themselves are powered.
        for (int[] l : lamps) {
            boolean lit = world.getBlockId(l[0], l[1], l[2]) == BlockRegistry.REDSTONE_LAMP_LIT;
            boolean next = blockPowered(world, l[0], l[1], l[2]);
            if (lit != next) {
                world.setBlock(l[0], l[1], l[2],
                        next ? BlockRegistry.REDSTONE_LAMP_LIT : BlockRegistry.REDSTONE_LAMP);
            }
        }

        // Command blocks fire once on the rising edge of power; meta tracks the
        // previous powered state so a held signal doesn't re-trigger.
        for (int[] c : commandBlocks) {
            boolean wasPowered = world.getMeta(c[0], c[1], c[2]) != 0;
            boolean powered = blockPowered(world, c[0], c[1], c[2]);
            if (powered && !wasPowered) {
                world.queueCommandBlock(c[0], c[1], c[2]);
            }
            if (powered != wasPowered) {
                world.setMeta(c[0], c[1], c[2], powered ? 1 : 0);
            }
        }
    }

    /** Multi-source BFS relaxation of dust strengths over the wire set. */
    private Map<Long, Integer> computeWirePower(World world, List<int[]> wires) {
        Map<Long, Integer> power = new HashMap<>();
        for (int[] w : wires) {
            power.put(key(w[0], w[1], w[2]), basePower(world, w[0], w[1], w[2]));
        }
        boolean changed = true;
        int passes = 0;
        while (changed && passes++ <= MAX_POWER) {
            changed = false;
            for (int[] w : wires) {
                long k = key(w[0], w[1], w[2]);
                int best = power.get(k);
                for (Direction d : DIRS) {
                    Integer neighbor = power.get(key(w[0] + d.dx, w[1] + d.dy, w[2] + d.dz));
                    if (neighbor != null && neighbor - 1 > best) {
                        best = neighbor - 1;
                    }
                }
                if (best > power.get(k)) {
                    power.put(k, best);
                    changed = true;
                }
            }
        }
        return power;
    }

    /** Strongest signal a non-wire source feeds directly into a dust block. */
    private int basePower(World world, int x, int y, int z) {
        int best = 0;
        for (Direction d : DIRS) {
            int nx = x + d.dx;
            int ny = y + d.dy;
            int nz = z + d.dz;
            int id = world.getBlockId(nx, ny, nz);
            int meta = world.getMeta(nx, ny, nz);
            int provided = switch (id) {
                case BlockRegistry.REDSTONE_BLOCK, BlockRegistry.REDSTONE_TORCH -> MAX_POWER;
                case BlockRegistry.LEVER -> (meta & 1) != 0 ? MAX_POWER : 0;
                case BlockRegistry.STONE_BUTTON -> meta > 0 ? MAX_POWER : 0;
                default -> {
                    // A solid block with a torch beneath it strongly powers dust.
                    Block block = BlockRegistry.get(id);
                    yield block.opaque
                            && world.getBlockId(nx, ny - 1, nz) == BlockRegistry.REDSTONE_TORCH
                            ? MAX_POWER : 0;
                }
            };
            if (provided > best) {
                best = provided;
            }
        }
        return best;
    }

    /**
     * Whether the block at this position receives redstone power: from an
     * adjacent source, a torch directly below (which powers the block above),
     * or any adjacent powered dust.
     */
    private boolean blockPowered(World world, int x, int y, int z) {
        for (Direction d : DIRS) {
            int nx = x + d.dx;
            int ny = y + d.dy;
            int nz = z + d.dz;
            int id = world.getBlockId(nx, ny, nz);
            int meta = world.getMeta(nx, ny, nz);
            switch (id) {
                case BlockRegistry.REDSTONE_BLOCK -> {
                    return true;
                }
                case BlockRegistry.LEVER -> {
                    if ((meta & 1) != 0) return true;
                }
                case BlockRegistry.STONE_BUTTON -> {
                    if (meta > 0) return true;
                }
                case BlockRegistry.REDSTONE_TORCH -> {
                    if (d == Direction.DOWN) return true; // torch below powers this block
                }
                case BlockRegistry.REDSTONE_WIRE -> {
                    if (meta > 0) return true;
                }
                default -> {
                }
            }
        }
        return false;
    }

    private static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF))
                | ((long) (z & 0x3FFFFFF) << 26)
                | ((long) (y & 0x1FF) << 52);
    }
}
