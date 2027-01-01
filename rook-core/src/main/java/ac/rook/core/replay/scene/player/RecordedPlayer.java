/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.player;

import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.packet.ViewerUuids;
import ac.rook.core.replay.scene.position.PositionSync;
import ac.rook.core.replay.scene.position.SpawnPositions;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.network.profile.GameProfile;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEquipment;
import ac.rook.protocol.packet.play.clientbound.entity.event.SwingAnimation;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddEntity;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.SwingAnimationType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// the player of the recording as an entity, which a server never sends to that player's own client
public final class RecordedPlayer {

    public static final double EYE_HEIGHT = 1.62; // Player.DEFAULT_EYE_HEIGHT

    private static final int DEFAULT_SWING_TICKS = 6; // SwingAnimation.DEFAULT

    private final SceneContext context;
    private final RecordedWorld world;

    public RecordedPlayer(SceneContext context, RecordedWorld world) {
        this.context = context;
        this.world = world;
    }

    public int viewerId() {
        return context.entityIds().applyAsInt(world.player().id());
    }

    public EntityPosition position() {
        EntityPosition player = world.playerEntity().orElseThrow().position();
        EntityPosition at = world.playerPosition().orElseThrow();
        return player.at(at.x(), at.y(), at.z());
    }

    public List<ClientboundPacket> spawn() {
        List<ClientboundPacket> packets = new ArrayList<>();
        if (!world.session().playerInfos().contains(context.recording().uniqueId())) {
            packets.add(playerInfo());
        }
        packets.add(addEntity());
        packets.add(equipment(world.player().inventory().equipment()));
        return packets;
    }

    public List<ClientboundPacket> sync() {
        return new PositionSync(context).packets(world.player().id(), position());
    }

    public SwingAnimation swing(
            InteractionHand hand, ac.rook.protocol.world.item.component.value.combat.@Nullable SwingAnimation ofItem) {
        SwingAnimation swing = context.rookProtocol().packet(Play.Clientbound.SWING_ANIMATION);
        swing.entityId(viewerId());
        swing.hand(hand);
        swing.animationType(ofItem != null ? ofItem.type() : SwingAnimationType.WHACK);
        swing.duration(ofItem != null ? ofItem.duration() : DEFAULT_SWING_TICKS);
        return swing;
    }

    SetEquipment equipment(Map<EquipmentSlot, ItemStack> items) {
        SetEquipment equipment = context.rookProtocol().packet(Play.Clientbound.SET_EQUIPMENT);
        equipment.entityId(viewerId());
        items.forEach(equipment::item);
        return equipment;
    }

    private PlayerInfoUpdate playerInfo() {
        UUID id = ViewerUuids.of(context.recording().uniqueId());
        GameProfile profile = GameProfile.of(id, context.recording().player());
        PlayerInfoUpdate update = context.rookProtocol().packet(Play.Clientbound.PLAYER_INFO_UPDATE);
        update.actions(Set.of(PlayerInfoUpdate.Action.ADD_PLAYER));
        update.entries(List.of(PlayerInfoUpdate.Entry.of(id).withProfile(profile)));
        return update;
    }

    private AddEntity addEntity() {
        AddEntity add = context.rookProtocol().packet(Play.Clientbound.ADD_ENTITY);
        add.entityId(viewerId());
        add.uuid(ViewerUuids.of(context.recording().uniqueId()));
        add.entityType(EntityType.PLAYER);
        add.motion(Vector3d.of(0.0, 0.0, 0.0));
        SpawnPositions.place(add, position());
        return add;
    }
}
