package com.minecraft.entity;

/**
 * A floating experience orb. It has no physics: once a player is within range
 * it slides toward them by linear interpolation each tick and is collected on
 * contact, adding its value to the player's experience.
 */
public class XpOrb {

    /** Squared distance at which the orb begins homing in on a player. */
    private static final double ATTRACT_SQ = 6 * 6;
    /** Squared distance at which the orb is collected. */
    private static final double COLLECT_SQ = 1.3 * 1.3;
    /** Ticks before an uncollected orb despawns (5 minutes). */
    private static final int LIFETIME = 6000;

    public double x;
    public double y;
    public double z;
    public double prevX;
    public double prevY;
    public double prevZ;
    public final int amount;
    public boolean removed;
    public int age;

    public XpOrb(double x, double y, double z, int amount) {
        this.x = this.prevX = x;
        this.y = this.prevY = y;
        this.z = this.prevZ = z;
        this.amount = amount;
    }

    /** Homes toward and is collected by the player; despawns after a while. */
    public void tick(Player player) {
        prevX = x;
        prevY = y;
        prevZ = z;
        if (++age > LIFETIME || player == null || player.health <= 0) {
            if (age > LIFETIME) {
                removed = true;
            }
            return;
        }
        double dx = player.x - x;
        double dy = player.y + 0.8 - y;
        double dz = player.z - z;
        double distSq = dx * dx + dy * dy + dz * dz;
        if (distSq < COLLECT_SQ) {
            player.addXp(amount);
            removed = true;
            return;
        }
        if (distSq < ATTRACT_SQ) {
            double dist = Math.sqrt(distSq);
            double speed = 0.2;
            x += dx / dist * speed;
            y += dy / dist * speed;
            z += dz / dist * speed;
        }
    }
}
