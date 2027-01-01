/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.client;

import ac.rook.core.check.impl.packet.PacketSession;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SpectatorTeleportTest {

    private PacketSession session;

    @BeforeEach
    void join() {
        session = new PacketSession(Release.V1_21_11);
        list(GameMode.ADVENTURE);
    }

    @Test
    void allowsTheMenuWhereOnlyTheTabEntryIsASpectator() {
        list(GameMode.SPECTATOR);
        teleport();

        assertThat(session.flags(SpectatorTeleport.INFO)).isZero();
    }

    // the client still has the entry before it
    @Test
    void allowsTheMenuUntilTheTabEntryReachedTheClient() {
        list(GameMode.SPECTATOR);
        session.serverTick(() -> sendEntry(GameMode.ADVENTURE));
        teleport();

        assertThat(session.flags(SpectatorTeleport.INFO)).isZero();
    }

    @Test
    void flagsATeleportThatNoMenuCanSend() {
        list(GameMode.SPECTATOR);
        list(GameMode.ADVENTURE);
        teleport();

        assertThat(session.flags(SpectatorTeleport.INFO)).isEqualTo(1);
    }

    private void list(GameMode mode) {
        session.serverTick(() -> sendEntry(mode));
        session.receivePings();
    }

    private void sendEntry(GameMode mode) {
        session.session()
                .sendPlayerInfo(
                        session.player().user().uniqueId(),
                        mode,
                        PlayerInfoUpdate.Action.ADD_PLAYER,
                        PlayerInfoUpdate.Action.UPDATE_GAME_MODE);
    }

    private void teleport() {
        session.send(Play.Serverbound.TELEPORT_TO_ENTITY, teleport -> teleport.uuid(new UUID(0L, 1L)));
        session.tickEnd();
    }
}
