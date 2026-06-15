package com.minecraft.village;

/**
 * A destination for village blocks during generation. Implementations clip
 * writes to whatever region they own (a single chunk), so the same village can
 * be stamped independently into each chunk it overlaps without writing out of
 * bounds.
 */
public interface BlockSink {
    void set(int x, int y, int z, int blockId);
}
