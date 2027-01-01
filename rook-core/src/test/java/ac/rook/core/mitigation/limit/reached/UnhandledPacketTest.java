/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.limit.reached;

import ac.rook.core.PlaySession;
import ac.rook.core.RookCore;
import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.exemption.Exempt;
import ac.rook.core.exemption.Exemption;
import ac.rook.core.exemption.ExemptionScope;
import ac.rook.core.mitigation.limit.LimitLog;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.item.Swing;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UnhandledPacketTest {

    private static final CheckInfo INFO = CheckInfo.of(CheckCategory.PACKET, "Failing", "Fails at a swing");

    private final LimitLog log = new LimitLog();
    private final PlaySession session = session();

    @Test
    void disconnectsTheClientAndCancelsThePacket() {
        byte[] tickEnd = session.written(Play.Serverbound.CLIENT_TICK_END, _ -> {});

        swing();
        session.send(tickEnd);

        assertThat(session.closed()).isEqualTo("Rook: disconnect.packetError");
        assertThat(session.toServer()).isEmpty();
        assertThat(log.alerted()).containsExactly("UNHANDLED_PACKET DISCONNECT failed to handle minecraft:swing");
    }

    @Test
    void onlyLogsForAnExemptPlayer() {
        Exemption exemption = new Exemption(
                () -> "Test", "", Duration.ofMinutes(1), ExemptionScope.EVERY_CHECK, Set.of(Exempt.PUNISHMENT));
        session.player().exemptions().start(exemption, 0);

        swing();
        session.tickEnd();

        assertThat(session.closed()).isNull();
        assertThat(session.toServer()).hasSize(2);
    }

    @Test
    void onlyRecordsAPlayerWhoseRecordingHoldsThePunishmentsBack() {
        log.holdsPunishmentsBack();

        swing();

        assertThat(session.closed()).isNull();
        assertThat(log.alerted()).isEmpty();
        assertThat(log.recorded()).containsExactly("packets.unhandled failed to handle minecraft:swing");
    }

    // what one player has or does reaches the others in packets of the server
    @Test
    void aPacketOfTheServerThatFailsDisconnectsNobody() {
        session.sendToClient((RookPlayer _) -> {
            throw new IllegalStateException("Fails at a packet of the server");
        });

        assertThat(session.closed()).isNull();
    }

    private void swing() {
        session.send(Play.Serverbound.SWING, swing -> swing.hand(InteractionHand.MAIN_HAND));
    }

    private PlaySession session() {
        CheckRegistry registry = new CheckRegistry(List.of(new RegisteredCheck(INFO, Failing::new)));
        RookCore.Platform platform = new RookCore.Platform(_ -> log, ViolationListener.none(), log);
        return new PlaySession(
                Release.V1_21_11, registry, new ConfigHolder(RookConfig.defaults(registry)), platform, true);
    }

    private static final class Failing implements PacketCheck<Swing> {

        @Override
        public PacketTypes<Swing> packetTypes() {
            return PacketTypes.of(Play.Serverbound.SWING);
        }

        @Override
        public void packet(RookPlayer player, Swing packet) {
            throw new IllegalStateException("Fails at a swing");
        }
    }
}
