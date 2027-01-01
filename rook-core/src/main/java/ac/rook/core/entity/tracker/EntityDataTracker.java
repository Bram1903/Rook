/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.tracker;

import ac.rook.core.entity.Entities;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.dimensions.PoseChange;
import ac.rook.core.entity.dimensions.SizeAttachments;
import ac.rook.core.entity.position.state.Sleeping;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes;
import ac.rook.protocol.packet.play.clientbound.entity.event.Animate;
import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.animal.Camel;
import ac.rook.protocol.world.entity.data.field.animal.equine.AbstractHorse;
import ac.rook.protocol.world.entity.data.field.animal.equine.HorseFlag;

import java.util.Set;

public final class EntityDataTracker {

    private static final int SET_TIME_TICKS = 20; // MinecraftServer.tickServer sends ClientboundSetTimePacket
    public static final int STAND_ANIM_TICKS = 6; // AbstractHorse.tick

    private final RookPlayer player;
    private final Entities entities;
    private final PlayerContext playerContext;
    private final Sleeping sleeping;

    public EntityDataTracker(RookPlayer player, PlayerContext playerContext) {
        this.player = player;
        this.entities = player.entities();
        this.playerContext = playerContext;
        this.sleeping =
                new Sleeping(playerContext, player.world(), player.user().protocol());
    }

    public void setEntityData(SetEntityData packet, AfterContext context) {
        if (player.isOwn(packet.entityId(), context)) {
            sleeping.updatePlayer(packet.entityData(EntityType.PLAYER));
        }
        TrackedEntity entity = entities.entity(packet.entityId(), context);
        if (entity == null) {
            return;
        }
        EntityData data = packet.entityData(entity.type());
        entity.dimensions().update(data);
        entity.updateGravity(data);
        updateCamelPose(entity, data);
        updateHorseStanding(entity, data);
        sleeping.update(entity, data);
        entity.position().update(data, playerContext.tick());
    }

    private void updateCamelPose(TrackedEntity entity, EntityData data) {
        if (data.has(Camel.LAST_POSE_CHANGE_TICK)) {
            PoseChange change = entity.dimensions().poseChange();
            change.changed();
            endAfterPong(change, SizeAttachments.CAMEL_POSE_TICKS + SET_TIME_TICKS);
        }
    }

    private void endAfterPong(PoseChange change, int ticks) {
        int sent = change.changes();
        player.queueToPostPing(() -> change.endsAt(player.ticks().count() + ticks, sent));
    }

    private void updateHorseStanding(TrackedEntity entity, EntityData data) {
        Set<HorseFlag> horseFlags = data.get(AbstractHorse.FLAGS);
        if (horseFlags == null || isCamel(entity.type())) {
            return;
        }
        PoseChange change = entity.dimensions().poseChange();
        if (horseFlags.contains(HorseFlag.STANDING)) {
            change.changed();
        } else if (change.open()) {
            endAfterPong(change, STAND_ANIM_TICKS);
        }
    }

    public void updateAttributes(UpdateAttributes packet, AfterContext context) {
        TrackedEntity entity = entities.entity(packet.entityId(), context);
        if (entity != null) {
            entity.dimensions().update(packet);
        }
    }

    public void animate(Animate packet, AfterContext context) {
        if (!Animate.Action.WAKE_UP.equals(packet.action())) {
            return;
        }
        if (player.isOwn(packet.entityId(), context)) {
            sleeping.stopSleepingOwn();
        }
        TrackedEntity entity = entities.entity(packet.entityId(), context);
        if (entity != null && entity.type().equals(EntityType.PLAYER)) {
            sleeping.stopSleeping(entity);
        }
    }

    public void entityEvent(EntityEvent packet, AfterContext context) {
        TrackedEntity entity = entities.entity(packet.entityId(), context);
        boolean died = entity != null
                && EntityEvent.Type.DEATH.equals(packet.event())
                && !entity.type().equals(EntityType.PLAYER);
        if (died) {
            entity.died(playerContext.transactions());
            sleeping.died(entity);
        }
    }

    private static boolean isCamel(EntityType type) {
        return type.equals(EntityType.CAMEL) || type.equals(EntityType.CAMEL_HUSK);
    }
}
