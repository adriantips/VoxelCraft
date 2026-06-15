package com.minecraft.block;

import com.minecraft.item.ToolType;
import com.minecraft.util.Direction;

public class Block {

    /**
     * How the block is meshed. CUBE is the normal full block; the others are
     * small non-cube props (a flat carpet of redstone dust, a thin torch post,
     * a low button pad, a lever base + handle) so they don't render as full
     * blocks.
     */
    public enum Shape { CUBE, FLAT, TORCH, BUTTON, LEVER, CROP, BED, DOOR }

    public Shape shape = Shape.CUBE;

    public final int id;
    public final String name;
    /** Fully blocks sight of neighboring faces (face culling). */
    public final boolean opaque;
    /** Has a collision box and can be targeted by the crosshair. */
    public final boolean solid;
    public final boolean liquid;
    /** Render faces even against a neighbor of the same block (leaves). */
    public final boolean drawSameId;
    /** Item id added to the inventory when mined; 0 (air) drops nothing. */
    public final int dropId;
    /** Drawn in the alpha-blended pass even though it is not a liquid. */
    public boolean translucent = false;
    /**
     * Targetable and breakable but has no collision box, so entities pass
     * through it (redstone wire, torches, levers).
     */
    public boolean noCollision = false;

    /** Seconds to mine bare-handed; negative means unbreakable (bedrock). */
    public float hardness = 1.0f;
    /** Tool family that mines this block faster. */
    public ToolType effectiveTool = ToolType.NONE;
    /** Block light this block emits (0-15); 0 means it is not a light source. */
    public int lightEmission = 0;
    /**
     * Minimum tool harvest level needed for drops: -1 drops with anything
     * (including bare hands), 0+ additionally requires {@link #effectiveTool}
     * of at least that level.
     */
    public int harvestLevel = -1;

    private final int[] faceTiles = new int[6];

    public Block(int id, String name, boolean opaque, boolean solid, boolean liquid, boolean drawSameId,
                 int topTile, int bottomTile, int sideTile) {
        this(id, name, opaque, solid, liquid, drawSameId, topTile, bottomTile, sideTile, id);
    }

    public Block(int id, String name, boolean opaque, boolean solid, boolean liquid, boolean drawSameId,
                 int topTile, int bottomTile, int sideTile, int dropId) {
        this.id = id;
        this.name = name;
        this.opaque = opaque;
        this.solid = solid;
        this.liquid = liquid;
        this.drawSameId = drawSameId;
        this.dropId = dropId;
        faceTiles[Direction.UP.ordinal()] = topTile;
        faceTiles[Direction.DOWN.ordinal()] = bottomTile;
        faceTiles[Direction.NORTH.ordinal()] = sideTile;
        faceTiles[Direction.SOUTH.ordinal()] = sideTile;
        faceTiles[Direction.WEST.ordinal()] = sideTile;
        faceTiles[Direction.EAST.ordinal()] = sideTile;
    }

    public Block(int id, String name, int tile) {
        this(id, name, true, true, false, false, tile, tile, tile);
    }

    public Block hardness(float seconds) {
        this.hardness = seconds;
        return this;
    }

    public Block light(int emission) {
        this.lightEmission = emission;
        return this;
    }

    public Block translucent() {
        this.translucent = true;
        return this;
    }

    public Block noCollision() {
        this.noCollision = true;
        return this;
    }

    public Block shape(Shape shape) {
        this.shape = shape;
        return this;
    }

    public Block tool(ToolType type) {
        return tool(type, -1);
    }

    public Block tool(ToolType type, int harvestLevel) {
        this.effectiveTool = type;
        this.harvestLevel = harvestLevel;
        return this;
    }

    /** Sets a distinct tile for one face (e.g. the crafting table front). */
    public Block faceTile(Direction face, int tile) {
        faceTiles[face.ordinal()] = tile;
        return this;
    }

    public boolean unbreakable() {
        return hardness < 0;
    }

    public int tile(Direction face) {
        return faceTiles[face.ordinal()];
    }
}
