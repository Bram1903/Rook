/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.entity.RecordedEntity;
import ac.rook.core.replay.world.entity.move.EntityMovement;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.core.replay.world.level.RecordedLevel;
import ac.rook.core.replay.world.packet.LastPackets;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.core.replay.world.player.LocalPlayer;
import ac.rook.core.replay.world.session.RecordedSession;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.login.Login;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;
import ac.rook.protocol.packet.play.clientbound.player.login.StartConfiguration;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;
import ac.rook.protocol.world.level.RespawnOutcome;

// what the client drops and gets as it enters or leaves a level
final class LevelChangeTracker {

    private final RecordedSession session;
    private final RecordedLevel level;
    private final LocalPlayer player;

    LevelChangeTracker(RecordedWorld world) {
        this.session = world.session();
        this.level = world.level();
        this.player = world.player();
    }

    void listen(PacketListeners listeners) {
        listeners.listen(Play.Clientbound.START_CONFIGURATION, this::startConfiguration);
        listeners.listen(Play.Clientbound.LOGIN, this::login);
        listeners.listen(Play.Clientbound.RESPAWN, this::respawn);
    }

    private void startConfiguration(StartConfiguration packet, PacketPlace place) {
        level.leave();
        player.leave();
    }

    private void login(Login packet, PacketPlace place) {
        player.join(packet.entityId());
        enter(packet, packet.commonPlayerSpawnInfo(), place);
        player.renew();
        addPlayer(packet, place);
    }

    private void respawn(Respawn packet, PacketPlace place) {
        RespawnOutcome outcome = RespawnOutcome.of(packet, level.dimension());
        if (outcome.replacesLevel()) {
            enter(packet, packet.commonPlayerSpawnInfo(), place);
        }
        player.renew();
        if (!outcome.keepsEntityData()) {
            addPlayer(packet, place);
        }
    }

    private void enter(ClientboundPacket by, CommonPlayerSpawnInfo spawnInfo, PacketPlace place) {
        level.enter(spawnInfo, player.id());
        level.packets().set(by.type(), place);
        player.dismount();
    }

    private void addPlayer(ClientboundPacket by, PacketPlace place) {
        EntityMovement movement = new EntityMovement(EntityPosition.ORIGIN, place);
        level.entities()
                .add(new RecordedEntity(player.id(), EntityType.PLAYER, movement, LastPackets.of(by.type(), place)));
    }
}
