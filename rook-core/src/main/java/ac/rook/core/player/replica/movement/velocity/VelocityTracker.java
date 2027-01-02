/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.velocity;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.update.PendingUpdates;
import ac.rook.core.player.replica.movement.fishing.CastHook;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.packet.play.clientbound.entity.move.AddEntityMotion;
import ac.rook.protocol.packet.play.clientbound.entity.move.SetEntityMotion;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate;
import ac.rook.protocol.packet.play.clientbound.world.effect.Explode;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.jspecify.annotations.Nullable;

public final class VelocityTracker {

    private final RookPlayer player;
    private final PendingUpdates<Velocity> velocities;

    public VelocityTracker(RookPlayer player) {
        this.player = player;
        this.velocities = player.velocities();
    }

    public void setEntityMotion(SetEntityMotion packet, AfterContext context) {
        if (player.isOwn(packet.entityId(), context)) {
            velocities.add(Velocity.set(packet.motionX(), packet.motionY(), packet.motionZ()));
        }
    }

    public void addEntityMotion(AddEntityMotion packet, AfterContext context) {
        if (player.isOwn(packet.entityId(), context)) {
            push(packet.impulseX(), packet.impulseY(), packet.impulseZ());
        }
    }

    public void explode(Explode packet, AfterContext context) {
        if (!context.cancelled() && packet.hasPlayerKnockback()) {
            push(packet.playerKnockbackX(), packet.playerKnockbackY(), packet.playerKnockbackZ());
        }
    }

    // Entity.addDeltaMovement
    private void push(double x, double y, double z) {
        if (Vector3d.finite(x, y, z)) {
            velocities.add(Velocity.add(x, y, z));
        }
    }

    public void entityEvent(EntityEvent packet, AfterContext context) {
        if (!context.cancelled() && EntityEvent.Type.RAVAGER_ROARED.equals(packet.event())) {
            velocities.add(Velocity.ravagerRoar(player.entities().entity(packet.entityId())));
        }
    }

    // ClientPacketListener.applyPlayerInfoUpdate, LocalPlayer.onGameModeChanged
    public void playerInfoUpdate(PlayerInfoUpdate packet, AfterContext context) {
        if (context.cancelled() || !packet.actions().contains(PlayerInfoUpdate.Action.UPDATE_GAME_MODE)) {
            return;
        }
        packet.forEachPlayer((id, _, gameMode) -> {
            boolean own = id.equals(player.user().uniqueId());
            if (own
                    && GameMode.SPECTATOR.equals(gameMode)
                    && !player.playerInfos().spectating(id)) {
                velocities.add(Velocity.spectator());
            }
        });
    }

    public void pulledByHook(CastHook hook, @Nullable TrackedEntity angler) {
        velocities.add(Velocity.hookPull(hook, angler));
    }

    public void tickEnd() {
        velocities.removeApplied();
    }
}
