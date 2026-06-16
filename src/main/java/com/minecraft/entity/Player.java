package com.minecraft.entity;

import com.minecraft.item.Food;
import com.minecraft.item.Foods;
import com.minecraft.item.Inventory;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import com.minecraft.world.World;

/**
 * Player physics tuned to feel like early Minecraft: 0.42 jump velocity,
 * 0.08 gravity, ground friction 0.546, ~4.3 m/s walking speed.
 */
public class Player extends LivingEntity {

    public static final double WIDTH = 0.6;
    public static final double HEIGHT = 1.8;
    public static final float EYE_HEIGHT = 1.62f;
    public static final int MAX_HEALTH = 20;
    /** Full hunger in half-drumsticks (20 = ten drumsticks). */
    public static final int MAX_HUNGER = 20;

    /** Double-tap window (ticks) for toggling flight with the jump key. */
    private static final int DOUBLE_TAP_TICKS = 7;
    /** Sprint speed multiplier (slightly faster than vanilla 1.3). */
    private static final float SPRINT_MULTIPLIER = 1.5f;
    /** Creative flight horizontal momentum cap ~10.92 m/s at 20 TPS. */
    private static final double FLY_ACCEL = 0.049;
    private static final double FLY_FRICTION = 0.91;
    /** Creative flight vertical momentum cap ~7.5 m/s at 20 TPS. */
    private static final double FLY_VERTICAL_ACCEL = 0.0375;
    private static final double FLY_VERTICAL_FRICTION = 0.9;

    public final Inventory inventory = new Inventory();
    public int selectedSlot = 0;

    /** Display name, shown on the third-person name tag and over other players. */
    public String name = "Player";

    public GameMode gameMode = GameMode.SURVIVAL;
    /** Whether creative flight is currently engaged. Persists across reloads. */
    public boolean flying;

    /** 64x64 ARGB skin pixels (modern Java UV layout); shared with the editor. */
    public int[] skinPixels = com.minecraft.texture.generated.PlayerSkin.defaultPixels();
    /** Slim (3px) arms when true, classic (4px) arms when false. */
    public boolean slimModel;
    /** Bumped whenever {@link #skinPixels} changes so the renderer re-uploads. */
    public int skinVersion;
    /** Camera viewpoint, cycled with F5. */
    public PerspectiveMode perspective = PerspectiveMode.FIRST_PERSON;
    /** Walk-cycle phase and smoothed 0..1 intensity for the third-person model. */
    public float limbSwing;
    public float limbSwingAmount;
    /** Movement flags recorded each tick to pose the third-person model. */
    public boolean sneaking;
    public boolean sprinting;

    /** Hunger (0-20 half-drumsticks) and hidden saturation reserve. */
    public int hunger = MAX_HUNGER;
    public float saturation = 5f;
    /** Activity meter; every 4 points drains one saturation/hunger point. */
    private float exhaustion;
    /** Cadence counter for natural regen and starvation (every 80 ticks). */
    private int foodTickTimer;

    /** Ticks left in the current eat action, and the action's full length. */
    public int eatingTicks;
    public int eatDuration;
    /** Nausea effect ticks remaining (view wobble); 0 = none. */
    public int nauseaTicks;

    /** Bed spawn point (Overworld); hasSpawn false → use the world spawn. */
    public boolean hasSpawn;
    public int spawnX;
    public int spawnY;
    public int spawnZ;
    /** True while sleeping in a bed (input suppressed, camera over the bed). */
    public boolean sleeping;

    /** Total experience points, and the level derived from it. */
    public int xpTotal;
    public int xpLevel;
    /** Snapshot of the inactive game mode's 36 inventory slots. */
    private ItemStack[] otherInventory = emptyInventory();

    private boolean prevJump;
    private int doubleTapTimer;

    /** Active timed status effects (raid-related), ticks remaining each. */
    private final java.util.EnumMap<StatusEffect, Integer> effects =
            new java.util.EnumMap<>(StatusEffect.class);

    /** Recipe ids unlocked for the recipe book (all of them in Creative). */
    private final java.util.Set<Integer> unlockedRecipes = new java.util.HashSet<>();

    public Player(World world) {
        super(world, WIDTH, HEIGHT, MAX_HEALTH);
    }

    /** Adds (or refreshes to the longer of) a timed status effect. */
    public void addEffect(StatusEffect effect, int ticks) {
        effects.merge(effect, ticks, Math::max);
    }

    public void removeEffect(StatusEffect effect) {
        effects.remove(effect);
    }

    public boolean hasEffect(StatusEffect effect) {
        return effects.containsKey(effect);
    }

    public int effectTicks(StatusEffect effect) {
        return effects.getOrDefault(effect, 0);
    }

    public java.util.Map<StatusEffect, Integer> effects() {
        return effects;
    }

    /** Counts down every active effect, dropping the expired ones. */
    private void tickEffects() {
        if (effects.isEmpty()) {
            return;
        }
        effects.entrySet().removeIf(e -> {
            int left = e.getValue() - 1;
            e.setValue(left);
            return left <= 0;
        });
    }

    private static ItemStack[] emptyInventory() {
        ItemStack[] slots = new ItemStack[Inventory.SIZE];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = ItemStack.empty();
        }
        return slots;
    }

    public boolean isCreative() {
        return gameMode == GameMode.CREATIVE;
    }

    // ---- recipe book ----------------------------------------------------

    public java.util.Set<Integer> unlockedRecipes() {
        return unlockedRecipes;
    }

    public boolean isRecipeUnlocked(int id) {
        return unlockedRecipes.contains(id);
    }

    public void unlockRecipe(int id) {
        unlockedRecipes.add(id);
    }

    /**
     * Discovers recipes from current holdings: every recipe that uses an item
     * the player is carrying is unlocked (and stays unlocked once found). In
     * Creative every recipe is available. Called each tick; once a recipe is in
     * the set the inner scan short-circuits, so the steady-state cost is small.
     */
    public void discoverRecipes() {
        var recipes = com.minecraft.item.CraftingManager.recipes();
        if (isCreative()) {
            if (unlockedRecipes.size() < recipes.size()) {
                for (var recipe : recipes) {
                    unlockedRecipes.add(recipe.id);
                }
            }
            return;
        }
        java.util.Set<Integer> held = new java.util.HashSet<>();
        for (int slot = 0; slot < Inventory.SIZE; slot++) {
            ItemStack stack = inventory.get(slot);
            if (!stack.isEmpty()) {
                held.add(stack.id());
            }
        }
        if (held.isEmpty()) {
            return;
        }
        for (var recipe : recipes) {
            if (unlockedRecipes.contains(recipe.id)) {
                continue;
            }
            for (int ingredient : recipe.ingredients()) {
                if (held.contains(ingredient)) {
                    unlockedRecipes.add(recipe.id);
                    break;
                }
            }
        }
    }

    /**
     * Switches game mode and applies the mode's player-stat rules immediately.
     * The inventory is shared across modes (like vanilla), so items grabbed in
     * creative carry over when switching back to survival.
     */
    public void setGameMode(GameMode mode) {
        if (mode == gameMode) {
            return;
        }
        gameMode = mode;

        if (mode == GameMode.CREATIVE) {
            health = maxHealth;
            hunger = MAX_HUNGER;
            saturation = 5f;
            eatingTicks = 0;
            hurtTime = 0;
            invulnTicks = 0;
            fallDistance = 0;
        } else {
            flying = false;
            health = maxHealth;
        }
    }

    public ItemStack[] otherInventory() {
        return otherInventory;
    }

    public void setOtherInventory(ItemStack[] slots) {
        if (slots != null && slots.length == Inventory.SIZE) {
            otherInventory = slots;
        }
    }

    @Override
    public boolean hurt(int damage) {
        return !isCreative() && super.hurt(damage);
    }

    /** Worn-armor points, capped at 20 (the full 80% reduction / 10 icons). */
    public int armorPoints() {
        return Math.min(20, inventory.totalArmorDefense());
    }

    /**
     * Applies worn armor before damage lands: each point cuts 4% (capped 80%),
     * and every hit wears each piece by {@code max(1, damage/4)}. Creative takes
     * no damage at all.
     */
    @Override
    protected int absorbDamage(int damage) {
        if (isCreative()) {
            return 0;
        }
        int defense = inventory.totalArmorDefense();
        if (defense <= 0) {
            return damage;
        }
        inventory.damageArmor(Math.max(1, damage / 4));
        return (int) Math.ceil(damage * (1.0 - Math.min(20, defense) * 0.04));
    }

    /**
     * One physics tick (20 TPS).
     *
     * @param forward -1..1 (S..W)
     * @param strafe  -1..1 (A..D)
     */
    public void tick(double forward, double strafe, boolean jumping, boolean sprinting, boolean sneaking) {
        prevX = x;
        prevY = y;
        prevZ = z;
        tickTimers();
        tickEffects();

        if (isCreative()) {
            // Creative is invincible and never starves; keep stats pinned.
            health = maxHealth;
            hunger = MAX_HUNGER;
            saturation = 5f;
            // Double-tap jump toggles flight.
            if (jumping && !prevJump) {
                if (doubleTapTimer > 0) {
                    flying = !flying;
                    doubleTapTimer = 0;
                } else {
                    doubleTapTimer = DOUBLE_TAP_TICKS;
                }
            }
        } else {
            flying = false;
        }
        if (doubleTapTimer > 0) {
            doubleTapTimer--;
        }
        prevJump = jumping;

        double wishX = 0;
        double wishZ = 0;
        double lenSq = forward * forward + strafe * strafe;
        if (lenSq > 1e-4) {
            double len = Math.sqrt(lenSq);
            forward /= len;
            strafe /= len;
            double sin = Math.sin(yaw);
            double cos = Math.cos(yaw);
            wishX = strafe * cos + forward * sin;
            wishZ = strafe * sin - forward * cos;
        }

        if (flying) {
            flyPhysics(wishX, wishZ, jumping, sneaking, sprinting);
            return;
        }

        double speedMultiplier = 1.0;
        if (sprinting && forward > 0 && !sneaking) {
            speedMultiplier = SPRINT_MULTIPLIER;
        }
        if (sneaking) {
            speedMultiplier = 0.3;
        }
        this.sneaking = sneaking;
        this.sprinting = speedMultiplier == SPRINT_MULTIPLIER;

        stepPhysics(wishX, wishZ, jumping, speedMultiplier);
        updateHunger(speedMultiplier == SPRINT_MULTIPLIER);
        updateLimbSwing();
    }

    /** Advances the walk cycle from horizontal travel, like {@link Mob}. */
    private void updateLimbSwing() {
        double dx = x - prevX;
        double dz = z - prevZ;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        limbSwingAmount += ((float) Math.min(horiz * 4, 1.0) - limbSwingAmount) * 0.4f;
        limbSwing += (float) horiz * 3f;
    }

    /**
     * Hunger upkeep (survival): movement adds exhaustion, every 4 points of
     * which drains a saturation then hunger point; high hunger slowly heals and
     * an empty belly starves down to half a heart.
     */
    private void updateHunger(boolean sprinting) {
        double dx = x - prevX;
        double dz = z - prevZ;
        double dist = Math.sqrt(dx * dx + dz * dz);
        exhaustion += (sprinting ? 0.1f : 0.01f) * (float) dist;
        while (exhaustion >= 4f) {
            exhaustion -= 4f;
            if (saturation > 0f) {
                saturation = Math.max(0f, saturation - 1f);
            } else if (hunger > 0) {
                hunger--;
            }
        }
        if (nauseaTicks > 0) {
            nauseaTicks--;
        }
        if (++foodTickTimer >= 80) {
            foodTickTimer = 0;
            if (hunger >= 18 && health < maxHealth) {
                health = Math.min(maxHealth, health + 1);
                exhaustion += 3f;
            } else if (hunger <= 0 && health > 1) {
                hurt(1);
            }
        }
    }

    /** Applies a food's nutrition, capping saturation at the new hunger level. */
    public void applyFood(Food food) {
        hunger = Math.min(MAX_HUNGER, hunger + food.hungerRestored());
        saturation = Math.min(hunger, saturation + food.hungerRestored() * food.saturationModifier());
    }

    /** Adds experience and recomputes the level. */
    public void addXp(int amount) {
        if (amount <= 0) {
            return;
        }
        xpTotal += amount;
        xpLevel = Xp.levelFor(xpTotal);
    }

    /** Returns true and spends {@code levels} if the player can afford them. */
    public boolean spendLevels(int levels) {
        if (levels <= 0) {
            return true;
        }
        if (xpLevel < levels) {
            return false;
        }
        xpLevel -= levels;
        xpTotal = Xp.totalForLevel(xpLevel);
        return true;
    }

    /** True if this item can be eaten now (rotten flesh ignores fullness). */
    public boolean canEat(int itemId) {
        if (itemId == ItemRegistry.ROTTEN_FLESH) {
            return true;
        }
        return Foods.get(itemId) != null && hunger < MAX_HUNGER;
    }

    /** Gravity-free creative flight with eased horizontal/vertical momentum. */
    private void flyPhysics(double wishX, double wishZ, boolean ascend, boolean descend, boolean sprinting) {
        double accel = FLY_ACCEL * (sprinting ? 2.0 : 1.0);
        velX += wishX * accel;
        velZ += wishZ * accel;

        double wishY = (ascend ? 1 : 0) - (descend ? 1 : 0);
        velY += wishY * FLY_VERTICAL_ACCEL * (sprinting ? 2.0 : 1.0);

        move(velX, velY, velZ);

        velX *= FLY_FRICTION;
        velZ *= FLY_FRICTION;
        velY *= FLY_VERTICAL_FRICTION;
        fallDistance = 0;
        updateLimbSwing();
        // Landing on the ground while flying drops the flight state, like MC.
        if (onGround) {
            flying = false;
        }
    }

    @Override
    protected String hurtSoundName() {
        return "player.hurt";
    }

    @Override
    protected String deathSoundName() {
        return "player.death";
    }

    /** Restores full health for a respawn. */
    public void revive() {
        health = maxHealth;
        hunger = MAX_HUNGER;
        saturation = 5f;
        exhaustion = 0f;
        eatingTicks = 0;
        nauseaTicks = 0;
        hurtTime = 0;
        invulnTicks = 0;
        fallDistance = 0;
        velX = 0;
        velY = 0;
        velZ = 0;
    }
}
