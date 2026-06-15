package com.minecraft.entity.mob;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.util.BlockPos;
import com.minecraft.util.MathUtil;
import com.minecraft.village.TradeOffer;
import com.minecraft.village.VillagerProfession;
import com.minecraft.village.VillagerTrades;
import com.minecraft.world.World;

import java.util.List;

/**
 * A village inhabitant: wanders by its daily schedule (workstation by day, bed
 * by night), flees zombies, never attacks, and trades with the player. Trades
 * are a profession-specific list whose unlocked prefix grows with trading
 * experience. Reputation is a flat per-player value used for trade discounts.
 */
public class Villager extends Mob {

    /** Ticks between automatic trade restocks (~2 real minutes at 20 TPS). */
    public static final int RESTOCK_INTERVAL = 2400;
    private static final double WORK_RADIUS = 4.0;
    private static final double ZOMBIE_FEAR_RANGE = 16.0;

    private VillagerProfession profession;
    private final List<TradeOffer> trades;
    /** Number of trades currently unlocked (a prefix of {@link #trades}). */
    private int unlockedCount;
    private int tradeCount;
    private int reputation;

    public BlockPos workstation;
    public BlockPos home;
    /** Village centre, used to keep idle wandering local. */
    public BlockPos villageCenter;

    private int restockTimer;
    private boolean fleeing;
    private boolean sleeping;

    public Villager(World world, double x, double y, double z) {
        this(world, x, y, z, VillagerProfession.UNEMPLOYED);
    }

    public Villager(World world, double x, double y, double z, VillagerProfession profession) {
        super(world, 0.6, 1.8, 20, x, y, z);
        this.profession = profession;
        this.trades = VillagerTrades.forProfession(profession);
        this.unlockedCount = Math.min(trades.size(), profession == VillagerProfession.UNEMPLOYED ? 0 : 2);
    }

    public VillagerProfession profession() {
        return profession;
    }

    /** Reassigns the job, rebuilding the trade list (used at workstation claim). */
    public void setProfession(VillagerProfession newProfession) {
        if (newProfession == profession) {
            return;
        }
        this.profession = newProfession;
        trades.clear();
        trades.addAll(VillagerTrades.forProfession(newProfession));
        unlockedCount = Math.min(trades.size(), newProfession == VillagerProfession.UNEMPLOYED ? 0 : 2);
        tradeCount = 0;
    }

    public List<TradeOffer> trades() {
        return trades;
    }

    public int unlockedCount() {
        return Math.min(unlockedCount, trades.size());
    }

    public int reputation() {
        return reputation;
    }

    public void addReputation(int amount) {
        reputation = MathUtil.clamp(reputation + amount, -100, 100);
    }

    /** Trade discount from reputation alone: 25% at >=30, 10% at >=10. */
    public double reputationDiscount() {
        return com.minecraft.village.Trades.reputationDiscount(reputation);
    }

    /** Records a completed trade: deplete a use, gain reputation, unlock more. */
    public void onTraded(TradeOffer offer) {
        offer.uses++;
        addReputation(1);
        if (++tradeCount % 2 == 0 && unlockedCount < trades.size()) {
            unlockedCount++;
        }
    }

    /** Refills every trade's usage budget. */
    public void restock() {
        for (TradeOffer offer : trades) {
            offer.uses = 0;
        }
    }

    public boolean hasTrades() {
        return unlockedCount() > 0;
    }

    @Override
    public boolean hostile() {
        return false;
    }

    @Override
    public boolean persistent() {
        return true;
    }

    @Override
    protected String soundName() {
        return "villager";
    }

    @Override
    protected double speedFactor() {
        return fleeing ? 1.0 : 0.5;
    }

    @Override
    public int xpReward() {
        return 0;
    }

    @Override
    protected void updateAI(Player player) {
        fleeing = false;
        if (restockTimer > 0) {
            restockTimer--;
        } else {
            restock();
            restockTimer = RESTOCK_INTERVAL;
        }

        // Nearby zombies always interrupt whatever the villager is doing.
        Mob threat = nearestThreat();
        if (threat != null) {
            flee(threat);
            return;
        }

        long tod = world.timeOfDay();
        if (tod >= 13000) {
            sleepOrRest();
        } else if (tod >= 12000 && home != null) {
            seek(home, 1.0);
        } else if (workstation != null) {
            seek(workstation, WORK_RADIUS);
        } else {
            idleNearCenter();
        }
    }

    /** The closest zombie (or zombie villager) within fear range, or null. */
    private Mob nearestThreat() {
        Mob best = null;
        double bestSq = ZOMBIE_FEAR_RANGE * ZOMBIE_FEAR_RANGE;
        for (Mob mob : world.mobs()) {
            if (mob.health <= 0 || !(mob instanceof Zombie)) {
                continue;
            }
            double dx = mob.x - x;
            double dz = mob.z - z;
            double distSq = dx * dx + dz * dz;
            if (distSq < bestSq) {
                bestSq = distSq;
                best = mob;
            }
        }
        return best;
    }

    /** Runs away from a threat at panic speed. */
    private void flee(Mob threat) {
        fleeing = true;
        sleeping = false;
        double dx = x - threat.x;
        double dz = z - threat.z;
        targetYaw = (float) Math.atan2(dx, -dz);
        headYaw = targetYaw;
        wishForward = 1;
    }

    /** Walk toward a target block, slowing to a stop within {@code radius}. */
    private void seek(BlockPos target, double radius) {
        sleeping = false;
        double dx = target.centerX() - x;
        double dz = target.centerZ() - z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        headYaw = (float) Math.atan2(dx, -dz);
        if (dist > radius) {
            targetYaw = headYaw;
            wishForward = 1;
        } else {
            wishForward = 0;
            wander();
        }
    }

    /** At night: stop and rest at the bed (or in place if homeless). */
    private void sleepOrRest() {
        if (home != null) {
            double dx = home.centerX() - x;
            double dz = home.centerZ() - z;
            if (dx * dx + dz * dz > 2.25) {
                seek(home, 1.0);
                return;
            }
        }
        sleeping = true;
        wishForward = 0;
    }

    /** Daytime amble for unemployed villagers, tethered near the centre. */
    private void idleNearCenter() {
        if (villageCenter != null) {
            double dx = villageCenter.centerX() - x;
            double dz = villageCenter.centerZ() - z;
            if (dx * dx + dz * dz > 16 * 16) {
                seek(villageCenter, 6.0);
                return;
            }
        }
        wander();
    }

    public boolean isSleeping() {
        return sleeping;
    }
}
