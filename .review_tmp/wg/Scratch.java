import com.minecraft.util.MathUtil;
import com.minecraft.util.Noise;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.Chunk;
import com.minecraft.world.ChunkGenerator;
import com.minecraft.world.World;

import java.util.Random;

public class Scratch {

    public static void main(String[] args) {
        chunkKeyRoundTrip();
        noiseWrapContinuity();
        noiseRangeAndSafety();
        generatorScan();
        setBlockMissingChunkHole();
        raycastBruteForce();
        raycastEdgeCases();
        maxYAfterRemoval();
    }

    static void chunkKeyRoundTrip() {
        int bad = 0;
        int[] vals = {Integer.MIN_VALUE, -100000, -65, -64, -2, -1, 0, 1, 2, 63, 64, 100000, Integer.MAX_VALUE};
        for (int cx : vals) {
            for (int cz : vals) {
                long key = World.chunkKey(cx, cz);
                int dx = (int) (key & 0xFFFFFFFFL); // ChunkRenderer.update decode
                int dz = (int) (key >> 32);
                if (dx != cx || dz != cz) {
                    bad++;
                    System.out.println("KEY MISMATCH: " + cx + "," + cz + " -> " + dx + "," + dz);
                }
            }
        }
        // uniqueness over a grid
        java.util.HashSet<Long> seen = new java.util.HashSet<>();
        for (int cx = -64; cx <= 64; cx++)
            for (int cz = -64; cz <= 64; cz++)
                if (!seen.add(World.chunkKey(cx, cz))) System.out.println("KEY COLLISION at " + cx + "," + cz);
        System.out.println("chunkKeyRoundTrip: bad=" + bad);
    }

    static void noiseWrapContinuity() {
        Noise n = new Noise(42L);
        double worst = 0;
        double[] boundaries = {256.0, 512.0, -256.0, 0.0, 131072.0};
        for (double b : boundaries) {
            for (int i = 0; i < 200; i++) {
                double y = i * 0.317 - 31.0;
                double lo = n.noise(b - 1e-6, y);
                double hi = n.noise(b + 1e-6, y);
                worst = Math.max(worst, Math.abs(hi - lo));
                lo = n.noise(y, b - 1e-6);
                hi = n.noise(y, b + 1e-6);
                worst = Math.max(worst, Math.abs(hi - lo));
            }
        }
        System.out.println("noiseWrapContinuity worst delta = " + worst);
    }

    static void noiseRangeAndSafety() {
        Noise n = new Noise(7L);
        Random r = new Random(3);
        double min = 1e9, max = -1e9;
        for (int i = 0; i < 2_000_000; i++) {
            double x = (r.nextDouble() - 0.5) * 2_000_000;
            double y = (r.nextDouble() - 0.5) * 2_000_000;
            double v = n.noise(x, y);
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        System.out.println("noise range over 2M samples: [" + min + ", " + max + "]");
    }

    static void generatorScan() {
        ChunkGenerator gen = new ChunkGenerator(2026L);
        int waterAboveSea = 0, floatingLog = 0, leavesBelowSurface = 0, nonBedrockFloor = 0,
                airUnderSurface = 0, chunksScanned = 0, oreOutsideStoneDepth = 0;
        for (int cx = -12; cx <= 12; cx++) {
            for (int cz = -12; cz <= 12; cz++) {
                Chunk c = new Chunk(cx, cz);
                gen.generate(c);
                chunksScanned++;
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        if (c.getBlockId(x, 0, z) != BlockRegistry.BEDROCK) nonBedrockFloor++;
                        int h = gen.height((cx << 4) + x, (cz << 4) + z);
                        for (int y = 1; y <= Math.max(h, ChunkGenerator.SEA_LEVEL); y++) {
                            int id = c.getBlockId(x, y, z);
                            if (id == BlockRegistry.WATER && y > ChunkGenerator.SEA_LEVEL) waterAboveSea++;
                            if (id == BlockRegistry.AIR && y <= h) airUnderSurface++;
                        }
                        // floating logs: log whose block below is air
                        for (int y = 1; y < c.maxY; y++) {
                            int id = c.getBlockId(x, y, z);
                            if (id == BlockRegistry.LOG && c.getBlockId(x, y - 1, z) == BlockRegistry.AIR
                                    && c.getBlockId(x, y - 1, z) != BlockRegistry.LOG) floatingLog++;
                        }
                    }
                }
            }
        }
        System.out.println("generatorScan chunks=" + chunksScanned + " waterAboveSea=" + waterAboveSea
                + " airUnderSurface=" + airUnderSurface + " floatingLog=" + floatingLog
                + " nonBedrockFloor=" + nonBedrockFloor);
    }

    static void setBlockMissingChunkHole() {
        World w = new World(99L);
        // player-ish placement into a chunk that has never been generated
        w.setBlock(1000, 64, 1000, BlockRegistry.STONE);
        // later, the streaming pass runs over that area with unlimited budget
        w.ensureChunksAround(1000.5, 1000.5, 3, Integer.MAX_VALUE);
        Chunk c = w.getChunk(1000 >> 4, 1000 >> 4);
        System.out.println("setBlockMissingChunkHole: chunk generated=" + c.generated
                + " bedrockAt(1000,0,1000)=" + (w.getBlockId(1000, 0, 1000) == BlockRegistry.BEDROCK)
                + " neighborChunkGenerated=" + w.getChunk((1000 >> 4) + 1, 1000 >> 4).generated);
    }

    static boolean solidAt(World w, int x, int y, int z) {
        var b = BlockRegistry.get(w.getBlockId(x, y, z));
        return b.solid && !b.liquid;
    }

    static void raycastBruteForce() {
        World w = new World(7L);
        w.ensureChunksAround(8, 8, 6, Integer.MAX_VALUE);
        Random r = new Random(11);
        int trials = 0, mismatches = 0, faceBad = 0;
        for (int i = 0; i < 60000; i++) {
            double ox = (r.nextDouble() - 0.5) * 160 + 8;
            double oz = (r.nextDouble() - 0.5) * 160 + 8;
            double oy = 40 + r.nextDouble() * 60;
            if (r.nextInt(5) == 0) ox = Math.floor(ox);     // exact-integer origins
            if (r.nextInt(5) == 0) oy = Math.floor(oy);
            if (r.nextInt(5) == 0) oz = Math.floor(oz);
            double dx = r.nextDouble() * 2 - 1, dy = r.nextDouble() * 2 - 1, dz = r.nextDouble() * 2 - 1;
            if (r.nextInt(6) == 0) dx = 0;
            if (r.nextInt(6) == 0) dy = 0;
            if (r.nextInt(6) == 0) dz = 0;
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < 1e-9) continue;
            dx /= len; dy /= len; dz /= len;
            int ocx = MathUtil.floor(ox), ocy = MathUtil.floor(oy), ocz = MathUtil.floor(oz);
            if (solidAt(w, ocx, ocy, ocz)) continue; // origin-inside-block tested separately
            trials++;
            double maxDist = 9.0;
            World.RayHit hit = w.raycast(ox, oy, oz, dx, dy, dz, maxDist);
            // brute force
            int bx = Integer.MIN_VALUE, by = 0, bz = 0;
            boolean found = false;
            double step = 5e-5;
            for (double t = 0; t <= maxDist; t += step) {
                int cxx = MathUtil.floor(ox + dx * t), cyy = MathUtil.floor(oy + dy * t), czz = MathUtil.floor(oz + dz * t);
                if (solidAt(w, cxx, cyy, czz)) { bx = cxx; by = cyy; bz = czz; found = true; break; }
            }
            boolean hitFound = hit != null;
            if (hitFound != found || (found && (hit.x() != bx || hit.y() != by || hit.z() != bz))) {
                mismatches++;
                if (mismatches <= 5) {
                    System.out.println("RAY MISMATCH o=(" + ox + "," + oy + "," + oz + ") d=(" + dx + "," + dy + "," + dz
                            + ") dda=" + (hit == null ? "null" : hit.x() + "," + hit.y() + "," + hit.z())
                            + " brute=" + (found ? bx + "," + by + "," + bz : "null"));
                }
            }
            if (hit != null) {
                int ax = hit.x() + hit.face().dx, ay = hit.y() + hit.face().dy, az = hit.z() + hit.face().dz;
                if (solidAt(w, ax, ay, az)) faceBad++; // face should open into the cell the ray came from (non-solid)
            }
        }
        System.out.println("raycastBruteForce trials=" + trials + " mismatches=" + mismatches + " faceIntoSolid=" + faceBad);
    }

    static void raycastEdgeCases() {
        World w = new World(0L);
        w.setBlock(0, 64, 0, BlockRegistry.STONE);

        // exact-integer origin moving in -x toward block
        World.RayHit a = w.raycast(2.0, 64.5, 0.5, -1, 0, 0, 5);
        System.out.println("edge -x exact-int origin: " + fmt(a));

        // origin exactly on the face plane of the block, moving away then toward
        World.RayHit b = w.raycast(1.0, 64.5, 0.5, -1, 0, 0, 5);
        System.out.println("edge on-face -x: " + fmt(b));
        World.RayHit c = w.raycast(1.0, 64.5, 0.5, 1, 0, 0, 5);
        System.out.println("edge on-face +x (away): " + fmt(c));

        // starting inside the solid block
        World.RayHit d = w.raycast(0.5, 64.5, 0.5, 1, 0, 0, 5);
        System.out.println("inside-block +x: " + fmt(d));
        w.setBlock(3, 64, 0, BlockRegistry.STONE);
        World.RayHit e = w.raycast(0.5, 64.5, 0.5, 1, 0, 0, 5);
        System.out.println("inside-block +x with wall at x=3: " + fmt(e));

        // ray starting exactly at integer corner going diagonal -x,-z
        w.setBlock(-2, 64, -2, BlockRegistry.STONE);
        World.RayHit f = w.raycast(0.0, 64.5, 0.0, -1, 0, -1, 6);
        System.out.println("corner diag -x-z: " + fmt(f));
    }

    static String fmt(World.RayHit h) {
        return h == null ? "null" : h.x() + "," + h.y() + "," + h.z() + " face=" + h.face();
    }

    static void maxYAfterRemoval() {
        World w = new World(5L);
        w.ensureChunksAround(8, 8, 0, Integer.MAX_VALUE);
        Chunk c = w.getChunk(0, 0);
        int before = c.maxY;
        // find the actual top non-air block in the chunk and remove every block at that level
        int top = -1;
        for (int y = 255; y >= 0 && top < 0; y--)
            for (int x = 0; x < 16 && top < 0; x++)
                for (int z = 0; z < 16; z++)
                    if (c.getBlockId(x, y, z) != BlockRegistry.AIR) { top = y; break; }
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++)
                w.setBlock(x, top, z, BlockRegistry.AIR);
        System.out.println("maxYAfterRemoval: top=" + top + " maxY before=" + before + " after=" + c.maxY
                + " (never shrinks; mesh loop bound stays a superset -> correctness ok, perf only)");
    }
}
