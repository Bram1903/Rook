/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.fishing;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.level.LevelListener;
import ac.rook.core.player.replica.movement.velocity.VelocityTracker;
import ac.rook.core.player.replica.vehicle.update.VehicleUpdateTracker;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddEntity;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.RemoveEntities;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.projectile.FishingHook;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;

public final class FishingHookTracker implements LevelListener {

    private final RookPlayer player;
    private final VelocityTracker velocity;
    private final VehicleUpdateTracker vehicle;
    private final boolean pullsDrivenVehicle;
    private final Int2ObjectOpenHashMap<CastHook> hooks = new Int2ObjectOpenHashMap<>();

    public FishingHookTracker(RookPlayer player, VelocityTracker velocity, VehicleUpdateTracker vehicle) {
        this.player = player;
        this.velocity = velocity;
        this.vehicle = vehicle;
        this.pullsDrivenVehicle = player.user().protocol().isAtLeast(Release.V26_3);
    }

    public void addEntity(AddEntity packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        hooks.remove(packet.entityId());
        Integer angler = packet.ownerId();
        if (EntityType.FISHING_BOBBER.equals(packet.entityType()) && angler != null && isPlayer(angler)) {
            hooks.put(packet.entityId(), new CastHook(player, packet, angler));
        }
    }

    public void setEntityData(SetEntityData packet, AfterContext context) {
        CastHook hook = hooks.get(packet.entityId());
        if (context.cancelled() || hook == null) {
            return;
        }
        Integer hooked = packet.entityData(EntityType.FISHING_BOBBER).get(FishingHook.HOOKED_ENTITY);
        if (hooked != null) {
            hook.hook(hooked - 1);
        }
    }

    public void entityEvent(EntityEvent packet, AfterContext context) {
        CastHook hook = hooks.get(packet.entityId());
        if (context.cancelled() || !EntityEvent.Type.FISHING_ROD_REEL_IN.equals(packet.event()) || hook == null) {
            return;
        }
        int hooked = hook.hooked();
        TrackedEntity angler = player.entities().entity(hook.angler());
        if (hooked == player.user().entityId()) {
            velocity.pulledByHook(hook, angler);
        } else if (pullsDrivenVehicle && player.vehicle().mayReceive(hooked)) {
            vehicle.pulledByHook(hooked, hook, angler);
        }
    }

    public boolean pullsPlayer(EntityEvent packet) {
        CastHook hook = hooks.get(packet.entityId());
        return hook != null
                && EntityEvent.Type.FISHING_ROD_REEL_IN.equals(packet.event())
                && hook.hooked() == player.user().entityId();
    }

    public void removeEntities(RemoveEntities packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        packet.entityIds().forEach(hooks::remove);
    }

    @Override
    public void newLevel() {
        hooks.clear();
    }

    private boolean isPlayer(int entity) {
        if (entity == player.user().entityId()) {
            return true;
        }
        TrackedEntity tracked = player.entities().entity(entity);
        return tracked != null && EntityType.PLAYER.equals(tracked.type());
    }
}
