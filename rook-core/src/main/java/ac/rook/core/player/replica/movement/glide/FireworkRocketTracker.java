/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.glide;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.level.LevelListener;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddEntity;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.RemoveEntities;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.projectile.FireworkRocketEntity;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

public final class FireworkRocketTracker implements LevelListener {

    private final RookPlayer player;
    private final FireworkRockets rockets;
    private final IntOpenHashSet attached = new IntOpenHashSet();

    public FireworkRocketTracker(RookPlayer player, FireworkRockets rockets) {
        this.player = player;
        this.rockets = rockets;
    }

    public void addEntity(AddEntity packet, AfterContext context) {
        if (!context.cancelled()) {
            remove(packet.entityId());
        }
    }

    public void setEntityData(SetEntityData packet, AfterContext context) {
        int rocket = packet.entityId();
        if (context.cancelled() || attached.contains(rocket) || !isRocket(rocket)) {
            return;
        }
        Integer target = packet.entityData(EntityType.FIREWORK_ROCKET).get(FireworkRocketEntity.ATTACHED_TO_TARGET);
        if (target != null && target == player.user().entityId()) {
            attached.add(rocket);
            rockets.attached().set(attached.size());
        }
    }

    public void removeEntities(RemoveEntities packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        packet.entityIds().forEach(this::remove);
    }

    @Override
    public void newLevel() {
        if (!attached.isEmpty()) {
            attached.clear();
            rockets.attached().set(0);
        }
    }

    private boolean isRocket(int entity) {
        TrackedEntity tracked = player.entities().entity(entity);
        return tracked != null && EntityType.FIREWORK_ROCKET.equals(tracked.type());
    }

    private void remove(int entity) {
        if (attached.remove(entity)) {
            rockets.attached().set(attached.size());
        }
    }
}
