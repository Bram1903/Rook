/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check;

import ac.rook.core.PlaySession;
import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.PacketGroups;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.common.serverbound.Pong;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// what the checks cost a packet on the player's thread: nothing where none flags, and the flag's own value where one
// does, with no listener and no recording behind it
class CheckAllocationTest {

    private static final int PACKETS = 10_000;
    private static final int ROUNDS = 3;

    private final com.sun.management.ThreadMXBean threads =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    @Test
    void aPacketNoCheckFlagsAllocatesNothing() {
        assertThat(allocatedPerPacket(CheckRegistry.standard())).isZero();
    }

    @Test
    void aFlagAllocatesOnlyItsViolationAndTheStatsOfItsPlayer() {
        assertThat(allocatedPerFlag(info().alertAt(0, 0))).isLessThanOrEqualTo(72);
    }

    @Test
    void anAlertAllocatesOnlyTheFlagsItCombinesOnTopOfThat() {
        assertThat(allocatedPerFlag(info())).isLessThanOrEqualTo(72 + 80);
    }

    private static CheckInfo info() {
        return CheckInfo.of(CheckCategory.PACKET, "Every Packet", "Flags every packet");
    }

    private double allocatedPerFlag(CheckInfo info) {
        double perFlag = allocatedPerPacket(new CheckRegistry(List.of(new RegisteredCheck(info, EveryPacket::new))));
        System.out.println("A flag with no listener allocates " + perFlag + " bytes");
        return perFlag;
    }

    private double allocatedPerPacket(CheckRegistry registry) {
        ConfigHolder config = new ConfigHolder(RookConfig.defaults(registry));
        PlaySession session = new PlaySession(Release.V26_4, registry, config, ViolationListener.none());
        RookPlayer player = session.player();
        Pong pong = session.packet(Play.Serverbound.PONG);
        for (int warm = 0; warm < 100_000; warm++) {
            player.checks().packet(pong, warm);
        }
        // the least of a few rounds: what a packet allocates it allocates in every round, and what the JVM allocates on
        // this thread once, as it compiles the loop again, it does not
        long least = Long.MAX_VALUE;
        for (int round = 0; round < ROUNDS; round++) {
            long before = threads.getCurrentThreadAllocatedBytes();
            for (int packet = 0; packet < PACKETS; packet++) {
                player.checks().packet(pong, packet);
            }
            least = Math.min(least, threads.getCurrentThreadAllocatedBytes() - before);
        }
        return (double) least / PACKETS;
    }

    private static final class EveryPacket implements PacketCheck<ServerboundPacket> {

        @Override
        public PacketTypes<ServerboundPacket> packetTypes() {
            return PacketGroups.EVERY;
        }

        @Override
        public void packet(RookPlayer player, ServerboundPacket packet) {
            flag(player);
        }
    }
}
