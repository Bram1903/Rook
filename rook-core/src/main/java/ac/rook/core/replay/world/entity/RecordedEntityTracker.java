/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.entity;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.entity.move.EntityMovement;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.core.replay.world.packet.LastPackets;
import ac.rook.core.replay.world.packet.LastPacketsMap;
import ac.rook.core.replay.world.packet.PacketKey;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.data.RemoveMobEffect;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEquipment;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateMobEffect;
import ac.rook.protocol.packet.play.clientbound.entity.link.SetEntityLink;
import ac.rook.protocol.packet.play.clientbound.entity.link.SetPassengers;
import ac.rook.protocol.packet.play.clientbound.entity.move.SetEntityMotion;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddEntity;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddExperienceOrb;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.RemoveEntities;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;

import java.util.UUID;

public final class RecordedEntityTracker {

    private final RecordedEntities entities;
    private final LastPacketsMap<UUID> playerInfos;

    public RecordedEntityTracker(RecordedEntities entities, LastPacketsMap<UUID> playerInfos) {
        this.entities = entities;
        this.playerInfos = playerInfos;
    }

    public void listen(PacketListeners listeners) {
        listeners.listen(Play.Clientbound.ADD_ENTITY, this::addEntity);
        listeners.listen(Play.Clientbound.ADD_EXPERIENCE_ORB, this::addExperienceOrb);
        listeners.listen(Play.Clientbound.REMOVE_ENTITIES, this::removeEntities);
        listeners.listen(Play.Clientbound.SET_ENTITY_DATA, this::setEntityData);
        listeners.listen(Play.Clientbound.UPDATE_ATTRIBUTES, this::updateAttributes);
        listeners.listen(Play.Clientbound.UPDATE_MOB_EFFECT, this::updateMobEffect);
        listeners.listen(Play.Clientbound.REMOVE_MOB_EFFECT, this::removeMobEffect);
        listeners.listen(Play.Clientbound.SET_EQUIPMENT, this::setEquipment);
        listeners.listen(Play.Clientbound.SET_PASSENGERS, this::setPassengers);
        listeners.listen(Play.Clientbound.SET_ENTITY_LINK, this::setEntityLink);
        listeners.listen(Play.Clientbound.SET_ENTITY_MOTION, this::setEntityMotion);
    }

    private void addEntity(AddEntity packet, PacketPlace place) {
        EntityType type = packet.entityType();
        if (type == null) {
            return;
        }
        EntityPosition at = EntityPosition.ORIGIN
                .at(packet.x(), packet.y(), packet.z())
                .rotated(packet.rotation())
                .withHeadYaw(packet.headYaw());
        LastPackets packets = LastPackets.of(packet.type(), place);
        if (type.equals(EntityType.PLAYER) && packet.uuid() != null) {
            // AbstractClientPlayer.getPlayerInfo keeps it after the server took it off the list
            playerInfos.get(packet.uuid()).ifPresent(packets::setAll);
        }
        entities.add(new RecordedEntity(packet.entityId(), type, new EntityMovement(at, place), packets));
    }

    private void addExperienceOrb(AddExperienceOrb packet, PacketPlace place) {
        EntityMovement movement =
                new EntityMovement(EntityPosition.ORIGIN.at(packet.x(), packet.y(), packet.z()), place);
        LastPackets packets = LastPackets.of(packet.type(), place);
        entities.add(new RecordedEntity(packet.entityId(), EntityType.EXPERIENCE_ORB, movement, packets));
    }

    private void removeEntities(RemoveEntities packet, PacketPlace place) {
        packet.entityIds().forEach(entities::remove);
    }

    private void setEntityData(SetEntityData packet, PacketPlace place) {
        packet.indexes().forEach(index -> set(packet.entityId(), new PacketKey(packet.type(), index), place));
    }

    private void updateAttributes(UpdateAttributes packet, PacketPlace place) {
        for (UpdateAttributes.AttributeSnapshot snapshot : packet.attributes()) {
            set(packet.entityId(), new PacketKey(packet.type(), snapshot.attribute()), place);
        }
    }

    private void updateMobEffect(UpdateMobEffect packet, PacketPlace place) {
        set(packet.entityId(), new PacketKey(packet.type(), packet.effect()), place);
    }

    private void removeMobEffect(RemoveMobEffect packet, PacketPlace place) {
        PacketKey effect = new PacketKey(Play.Clientbound.UPDATE_MOB_EFFECT, packet.effect());
        entities.get(packet.entityId()).ifPresent(entity -> entity.packets().remove(effect));
    }

    private void setEquipment(SetEquipment packet, PacketPlace place) {
        for (EquipmentSlot slot : packet.slots()) {
            set(packet.entityId(), new PacketKey(packet.type(), slot), place);
        }
    }

    private void setPassengers(SetPassengers packet, PacketPlace place) {
        set(packet.vehicle(), PacketKey.whole(packet.type()), place);
    }

    private void setEntityLink(SetEntityLink packet, PacketPlace place) {
        set(packet.sourceId(), PacketKey.whole(packet.type()), place);
    }

    private void setEntityMotion(SetEntityMotion packet, PacketPlace place) {
        set(packet.entityId(), PacketKey.whole(packet.type()), place);
    }

    private void set(int entityId, PacketKey key, PacketPlace place) {
        entities.get(entityId).ifPresent(entity -> entity.packets().set(key, place));
    }
}
