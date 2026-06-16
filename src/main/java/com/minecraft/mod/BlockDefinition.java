package com.minecraft.mod;

import com.minecraft.block.Block;
import com.minecraft.item.ItemStack;
import com.minecraft.item.ToolType;

import java.util.function.BiConsumer;

/**
 * Immutable description of a modded block, assembled with {@link #builder()}.
 * Holding only data (no numeric id or atlas tile) lets the registry allocate
 * those when {@link BlockRegistry#register} is called, so two mods never clash.
 *
 * <p>The {@code textureGenerator} receives a 16x16 ARGB pixel array (length 256,
 * row-major) and the atlas slot index it will occupy; fill the array in place.
 */
public final class BlockDefinition {

    private final String id;
    private final float hardness;
    private final float resistance;
    private final int lightEmission;
    private final Block.Shape shape;
    private final BiConsumer<int[], Integer> textureGenerator;
    private final ItemStack[] drops;
    private final ToolType tool;
    private final int toolTier;

    private BlockDefinition(Builder b) {
        this.id = b.id;
        this.hardness = b.hardness;
        this.resistance = b.resistance;
        this.lightEmission = b.lightEmission;
        this.shape = b.shape;
        this.textureGenerator = b.textureGenerator;
        this.drops = b.drops;
        this.tool = b.tool;
        this.toolTier = b.toolTier;
    }

    public String id() {
        return id;
    }

    public float hardness() {
        return hardness;
    }

    public float resistance() {
        return resistance;
    }

    public int lightEmission() {
        return lightEmission;
    }

    public Block.Shape shape() {
        return shape;
    }

    public BiConsumer<int[], Integer> textureGenerator() {
        return textureGenerator;
    }

    /** Stacks dropped when broken, or null to drop the block itself. */
    public ItemStack[] drops() {
        return drops;
    }

    public ToolType tool() {
        return tool;
    }

    public int toolTier() {
        return toolTier;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String id;
        private float hardness = 1.0f;
        private float resistance = 1.0f;
        private int lightEmission = 0;
        private Block.Shape shape = Block.Shape.CUBE;
        private BiConsumer<int[], Integer> textureGenerator;
        private ItemStack[] drops;
        private ToolType tool = ToolType.NONE;
        private int toolTier = -1;

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        /** Break time in seconds bare-handed; negative is unbreakable. */
        public Builder hardness(float seconds) {
            this.hardness = seconds;
            return this;
        }

        public Builder resistance(float resistance) {
            this.resistance = resistance;
            return this;
        }

        /** Block light emitted, 0-15. */
        public Builder lightEmission(int level) {
            this.lightEmission = Math.max(0, Math.min(15, level));
            return this;
        }

        public Builder shape(Block.Shape shape) {
            this.shape = shape;
            return this;
        }

        public Builder textureGenerator(BiConsumer<int[], Integer> fn) {
            this.textureGenerator = fn;
            return this;
        }

        /** Drops produced when broken; pass nothing to drop the block itself. */
        public Builder drops(ItemStack... drops) {
            this.drops = drops;
            return this;
        }

        public Builder tool(ToolType type, int tier) {
            this.tool = type;
            this.toolTier = tier;
            return this;
        }

        public BlockDefinition build() {
            if (id == null || id.isBlank()) {
                throw new IllegalStateException("BlockDefinition requires an id");
            }
            return new BlockDefinition(this);
        }
    }
}
