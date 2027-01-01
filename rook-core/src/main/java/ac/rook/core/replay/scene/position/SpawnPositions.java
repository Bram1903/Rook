/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.position;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.entity.RecordedEntity;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddEntity;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddExperienceOrb;
import ac.rook.protocol.world.entity.data.field.living.LivingEntity;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.SequencedMap;

public final class SpawnPositions {

    private final RecordedWorld world;
    private final SequencedMap<Integer, RecordedEntity> movedSleepers = new LinkedHashMap<>();

    public SpawnPositions(RecordedWorld world) {
        this.world = world;
    }

    public static void place(AddEntity packet, EntityPosition position) {
        packet.position(position.vector());
        packet.rotation(position.rotation());
        packet.headYaw(position.headYaw());
    }

    public void correct(ClientboundPacket packet, PacketPlace sent) {
        switch (packet) {
            case AddEntity add -> world.entity(add.entityId()).ifPresent(entity -> place(add, entity.position()));
            case AddExperienceOrb orb ->
                world.entity(orb.entityId())
                        .ifPresent(entity -> orb.position(entity.position().vector()));
            case SetEntityData data -> world.entity(data.entityId()).ifPresent(entity -> sleep(data, entity, sent));
            default -> {}
        }
    }

    public Collection<RecordedEntity> movedSleepers() {
        return movedSleepers.values();
    }

    // LivingEntity.onSyncedDataUpdated puts a sleeper in its bed again
    private void sleep(SetEntityData packet, RecordedEntity entity, PacketPlace sent) {
        if (packet.entityData(entity.type()).get(LivingEntity.SLEEPING_POSITION) != null
                && entity.movement().movedSince(sent)
                && entity.id() != world.player().id()) {
            movedSleepers.put(entity.id(), entity);
        }
    }
}
