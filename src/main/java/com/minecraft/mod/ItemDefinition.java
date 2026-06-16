package com.minecraft.mod;

import com.minecraft.item.ToolType;

import java.util.function.Consumer;

/**
 * Immutable description of a modded item, assembled with {@link #builder()}.
 * Optional food / tool / armor components mirror the game's item behaviours.
 * The {@code spriteGenerator} receives a 16x16 ARGB pixel array (length 256,
 * row-major); fill it in place.
 */
public final class ItemDefinition {

    /** Optional food behaviour. */
    public record Food(int hunger, float saturation) {
    }

    /** Optional tool behaviour. */
    public record Tool(ToolType type, int tier, float speed, int durability) {
    }

    /** Optional armor behaviour. */
    public record Armor(ArmorSlot slot, int protection) {
    }

    private final String id;
    private final String displayName;
    private final int maxStackSize;
    private final Consumer<int[]> spriteGenerator;
    private final Food food;
    private final Tool tool;
    private final Armor armor;

    private ItemDefinition(Builder b) {
        this.id = b.id;
        this.displayName = b.displayName;
        this.maxStackSize = b.maxStackSize;
        this.spriteGenerator = b.spriteGenerator;
        this.food = b.food;
        this.tool = b.tool;
        this.armor = b.armor;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public int maxStackSize() {
        return maxStackSize;
    }

    public Consumer<int[]> spriteGenerator() {
        return spriteGenerator;
    }

    public Food food() {
        return food;
    }

    public Tool tool() {
        return tool;
    }

    public Armor armor() {
        return armor;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String id;
        private String displayName;
        private int maxStackSize = 64;
        private Consumer<int[]> spriteGenerator;
        private Food food;
        private Tool tool;
        private Armor armor;

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder displayName(String name) {
            this.displayName = name;
            return this;
        }

        public Builder maxStackSize(int n) {
            this.maxStackSize = Math.max(1, n);
            return this;
        }

        public Builder spriteGenerator(Consumer<int[]> fn) {
            this.spriteGenerator = fn;
            return this;
        }

        public Builder foodComponent(int hunger, float saturation) {
            this.food = new Food(hunger, saturation);
            return this;
        }

        public Builder toolComponent(ToolType type, int tier, float speed, int durability) {
            this.tool = new Tool(type, tier, speed, durability);
            this.maxStackSize = 1;
            return this;
        }

        public Builder armorComponent(ArmorSlot slot, int protection) {
            this.armor = new Armor(slot, protection);
            this.maxStackSize = 1;
            return this;
        }

        public ItemDefinition build() {
            if (id == null || id.isBlank()) {
                throw new IllegalStateException("ItemDefinition requires an id");
            }
            if (displayName == null) {
                displayName = id;
            }
            return new ItemDefinition(this);
        }
    }
}
