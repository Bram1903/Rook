/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands;

import ac.rook.core.check.impl.block.breaking.hands.BreakSwing;
import ac.rook.core.check.impl.packet.PacketSession;
import ac.rook.core.check.impl.packet.hands.swing.SwingAttack;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate.Action;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class UnsentSwingTest {

    private static final int TARGET = 7;

    @ParameterizedTest
    @CsvSource({"V1_21_10,SPECTATOR,1", "V1_21_11,SPECTATOR,0", "V1_21_11,SURVIVAL,1"})
    void expectsTheSwingVanillaSends(String release, String listed, int flags) throws Exception {
        PacketSession session =
                new PacketSession((Release) Release.class.getField(release).get(null));
        GameMode mode = (GameMode) GameMode.class.getField(listed).get(null);
        session.serverTick(() -> session.session()
                .sendPlayerInfo(session.player().user().uniqueId(), mode, Action.ADD_PLAYER, Action.UPDATE_GAME_MODE));
        session.serverTick(() -> new WorldSession(session.session()).groundChunk(0, 0));
        session.receivePings();
        session.tickEnd();

        session.send(Play.Serverbound.INTERACT, attack -> {
            attack.entityId(TARGET);
            attack.action(Interact.Action.ATTACK);
        });
        session.tickEnd();
        session.send(Play.Serverbound.PLAYER_ACTION, dig -> {
            dig.action(PlayerAction.Action.START_DESTROY_BLOCK);
            dig.position(new BlockPosition(0, 63, 0));
            dig.direction(Direction.UP);
        });
        session.tickEnd();
        session.tickEnd();

        assertThat(session.flags(SwingAttack.INFO)).isEqualTo(flags);
        assertThat(session.flags(BreakSwing.INFO)).isEqualTo(flags);
    }
}
