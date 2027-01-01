/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position;

import ac.rook.core.entity.dimensions.TrackedDimensions;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddEntity;
import ac.rook.protocol.world.entity.EntityType;

import java.util.Set;

// where an item or a projectile can have got from where the server sent it last, as the client moves it too
final class OwnMotion {

    static final Set<EntityType> TYPES = Set.of(
            EntityType.ITEM,
            EntityType.EXPERIENCE_ORB,
            EntityType.TNT,
            EntityType.FALLING_BLOCK,
            EntityType.ENDER_PEARL,
            EntityType.EYE_OF_ENDER,
            EntityType.SNOWBALL,
            EntityType.EGG,
            EntityType.EXPERIENCE_BOTTLE,
            EntityType.SPLASH_POTION,
            EntityType.LINGERING_POTION,
            EntityType.FISHING_BOBBER,
            EntityType.FIREWORK_ROCKET,
            EntityType.LLAMA_SPIT,
            EntityType.ARROW,
            EntityType.SPECTRAL_ARROW,
            EntityType.TRIDENT);

    private static final double MAX_GRAVITY = 0.07; // ThrownExperienceBottle.getDefaultGravity
    private static final double PLAYER_PULL = 0.1; // ExperienceOrb.followNearbyPlayer
    private static final double FLUID_PUSH = 0.014; // EntityFluidInteraction, water

    private final ClientTicks ticks;
    private final Transactions transactions;
    private final int updateInterval;
    private final double push;
    private final Area motion = new Area();
    private final PossiblePosition reached = new PossiblePosition();
    private long updatedAt;
    private int updates;

    OwnMotion(AddEntity added, int updateInterval, ClientTicks ticks, Transactions transactions) {
        this.ticks = ticks;
        this.transactions = transactions;
        this.updateInterval = updateInterval;
        this.push = added.entityType().equals(EntityType.EXPERIENCE_ORB) ? PLAYER_PULL : FLUID_PUSH;
        this.updatedAt = ticks.count();
        sent(added.motionX(), added.motionY(), added.motionZ());
    }

    void sent(double x, double y, double z) {
        include(x, y, z);
        int update = ++updates;
        transactions.queueToPostPing(() -> {
            updatedAt = ticks.count();
            if (update == updates) {
                motion.clear();
                include(x, y, z);
            }
        });
    }

    private void include(double x, double y, double z) {
        motion.x().include(x);
        motion.y().include(y);
        motion.z().include(z);
    }

    void moved() {
        transactions.queueToPostPing(() -> updatedAt = ticks.count());
    }

    // ServerEntity.sendChanges sends one that moves each interval, so one it sent nothing of for longer lies still
    boolean mayHaveReached(AxisAlignedBox box, PossiblePosition from, TrackedDimensions size) {
        long moved = ticks.count() - updatedAt + 1;
        if (moved > 2L * updateInterval) {
            return false;
        }
        double pushed = push * moved * moved / 2.0;
        double fallen = MAX_GRAVITY * moved * moved / 2.0;
        reached.set(
                from.minX() + back(motion.x(), moved) - pushed,
                from.minY() + back(motion.y(), moved) - pushed - fallen,
                from.minZ() + back(motion.z(), moved) - pushed,
                from.maxX() + ahead(motion.x(), moved) + pushed,
                from.maxY() + ahead(motion.y(), moved) + pushed,
                from.maxZ() + ahead(motion.z(), moved) + pushed);
        return reached.intersects(box, size.sideways(), size.below(), size.above());
    }

    private static double back(Span motion, long moved) {
        return Math.min(0.0, motion.min() * moved);
    }

    private static double ahead(Span motion, long moved) {
        return Math.max(0.0, motion.max() * moved);
    }
}
