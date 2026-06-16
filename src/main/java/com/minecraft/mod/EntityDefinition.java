package com.minecraft.mod;

/**
 * Immutable description of a modded entity, assembled with {@link #builder()}.
 * The renderer and AI are optional functional hooks; the loot table is rolled
 * on death.
 */
public final class EntityDefinition {

    private final String id;
    private final float health;
    private final float speed;
    private final EntityRenderer renderer;
    private final EntityAI ai;
    private final LootTable drops;

    private EntityDefinition(Builder b) {
        this.id = b.id;
        this.health = b.health;
        this.speed = b.speed;
        this.renderer = b.renderer;
        this.ai = b.ai;
        this.drops = b.drops;
    }

    public String id() {
        return id;
    }

    public float health() {
        return health;
    }

    public float speed() {
        return speed;
    }

    public EntityRenderer renderer() {
        return renderer;
    }

    public EntityAI ai() {
        return ai;
    }

    public LootTable drops() {
        return drops;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String id;
        private float health = 20f;
        private float speed = 0.25f;
        private EntityRenderer renderer;
        private EntityAI ai;
        private LootTable drops;

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder health(float health) {
            this.health = health;
            return this;
        }

        public Builder speed(float speed) {
            this.speed = speed;
            return this;
        }

        public Builder renderer(EntityRenderer renderer) {
            this.renderer = renderer;
            return this;
        }

        public Builder ai(EntityAI ai) {
            this.ai = ai;
            return this;
        }

        public Builder drops(LootTable drops) {
            this.drops = drops;
            return this;
        }

        public EntityDefinition build() {
            if (id == null || id.isBlank()) {
                throw new IllegalStateException("EntityDefinition requires an id");
            }
            return new EntityDefinition(this);
        }
    }
}
