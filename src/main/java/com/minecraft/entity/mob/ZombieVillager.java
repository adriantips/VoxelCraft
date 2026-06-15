package com.minecraft.entity.mob;

import com.minecraft.entity.Player;
import com.minecraft.village.VillagerProfession;
import com.minecraft.world.World;

/**
 * A villager turned undead. Behaves exactly like a {@link Zombie} but keeps the
 * victim's profession so curing restores the right job. Curing is a two-step
 * ritual: weaken with a Splash Potion of Weakness, then feed a Golden Apple to
 * start a timed conversion during which the mob shudders before turning back.
 */
public class ZombieVillager extends Zombie {

    /** Conversion duration once cured (~100 s at 20 TPS). */
    public static final int CONVERSION_TICKS = 2000;

    private final VillagerProfession profession;
    private boolean weakened;
    /** Ticks left in an active cure, or -1 when not converting. */
    private int conversionTime = -1;

    public ZombieVillager(World world, double x, double y, double z) {
        this(world, x, y, z, VillagerProfession.UNEMPLOYED);
    }

    public ZombieVillager(World world, double x, double y, double z, VillagerProfession profession) {
        super(world, x, y, z);
        this.profession = profession;
    }

    public VillagerProfession profession() {
        return profession;
    }

    public boolean isConverting() {
        return conversionTime >= 0;
    }

    /** Applies the Weakness effect (a thrown/used Splash Potion of Weakness). */
    public void weaken() {
        weakened = true;
    }

    /**
     * Feeds a Golden Apple. Only starts the cure when already weakened.
     *
     * @return true if the cure was started
     */
    public boolean tryCure() {
        if (weakened && conversionTime < 0) {
            conversionTime = CONVERSION_TICKS;
            return true;
        }
        return false;
    }

    @Override
    protected void updateAI(Player player) {
        if (conversionTime >= 0) {
            // Shudder in place while the cure runs; don't chase or attack.
            wishForward = 0;
            headYaw = yaw + (float) ((random.nextDouble() - 0.5) * 0.4);
            conversionTime--;
            if (conversionTime < 0) {
                cure();
            }
            return;
        }
        super.updateAI(player);
    }

    private void cure() {
        removed = true;
        Villager villager = new Villager(world, x, y, z, profession);
        villager.addReputation(20);
        world.queueSpawn(villager);
        playSound("mob.villager.say");
    }
}
