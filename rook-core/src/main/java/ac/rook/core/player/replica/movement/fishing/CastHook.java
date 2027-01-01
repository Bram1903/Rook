/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.fishing;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.Area;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddEntity;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

// FishingHook.tick
public final class CastHook {

    private static final int NONE = -1;
    private static final double GRAVITY = 0.03;
    private static final double INERTIA = 0.92;
    private static final int MAX_FLIGHT = 20; // the server sends where it is every 5
    private static final int TICKS_TO_FOLLOW = 2; // one to end its flight, one to move to whom it hooked

    private final RookPlayer player;
    private final @Nullable TrackedEntity bobber;
    private final double x;
    private final double y;
    private final double z;
    private final double motionX;
    private final double motionY;
    private final double motionZ;
    private final long castPing;
    private final long castTick;

    @Getter(AccessLevel.PACKAGE)
    private final int angler;

    @Getter(AccessLevel.PACKAGE)
    private int hooked = NONE;

    private long hookedPing = Transactions.NOT_RECEIVED;

    CastHook(RookPlayer player, AddEntity cast, int angler) {
        this.player = player;
        this.bobber = player.entities().entity(cast.entityId());
        this.x = cast.x();
        this.y = cast.y();
        this.z = cast.z();
        this.motionX = cast.motionX();
        this.motionY = cast.motionY();
        this.motionZ = cast.motionZ();
        this.angler = angler;
        this.castPing = player.transactions().lastTransactionSent();
        this.castTick = player.ticks().count() + 1;
    }

    void hook(int entity) {
        hooked = entity;
        hookedPing = player.transactions().lastTransactionSent();
    }

    public void includePosition(Area into, Mover mover) {
        if (bobber != null) {
            PossiblePosition at = bobber.position().now();
            include(into, at.minX(), at.minY(), at.minZ());
            include(into, at.maxX(), at.maxY(), at.maxZ());
        }
        includeFlight(into, player.ticks().count() + (mover == Mover.PLAYER ? 0 : 1));
    }

    private void includeFlight(Area into, long now) {
        long landed = player.transactions().receivedTick(hookedPing + 1);
        if (landed != Transactions.NOT_RECEIVED && now >= landed + TICKS_TO_FOLLOW) {
            return;
        }
        long flown = Math.min(now, landed) - firstTick();
        if (flown > MAX_FLIGHT) {
            return;
        }
        double x = this.x;
        double y = this.y;
        double z = this.z;
        double motionX = this.motionX;
        double motionY = this.motionY;
        double motionZ = this.motionZ;
        for (int tick = 0; tick < flown; tick++) {
            motionY -= GRAVITY;
            x += motionX;
            y += motionY;
            z += motionZ;
            motionX *= INERTIA;
            motionY *= INERTIA;
            motionZ *= INERTIA;
            include(into, x, y, z);
        }
    }

    private static void include(Area into, double x, double y, double z) {
        into.x().include(x);
        into.y().include(y);
        into.z().include(z);
    }

    private long firstTick() {
        Transactions transactions = player.transactions();
        return transactions.receivedTickKnown(castPing)
                ? Math.max(castTick, transactions.receivedTick(castPing))
                : castTick;
    }
}
