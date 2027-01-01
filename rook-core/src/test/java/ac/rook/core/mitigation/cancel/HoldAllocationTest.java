/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.cancel;

import ac.rook.core.PlaySession;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.event.packet.Hold;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.entity.Attack;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;

import static org.assertj.core.api.Assertions.assertThat;

// what the hold costs a packet on the player's thread at both positions, with the library's own part left out
class HoldAllocationTest {

    private static final int TICKS = 10_000;
    private static final int ROUNDS = 3;

    private final com.sun.management.ThreadMXBean threads =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    private final PlaySession session = new PlaySession(Release.V26_4);
    private final RookPlayer player = session.player();
    private final Attack attack = session.packet(Play.Serverbound.ATTACK, packet -> packet.entityId(1));
    private final Packet packet = new Packet();
    private long serial = 1_000;

    @Test
    void aTickNothingHoldsAllocatesNothing() {
        assertThat(allocatedPerTick(false)).isZero();
    }

    @Test
    void aHeldTickNoMitigationCancelsAllocatesNothing() {
        assertThat(allocatedPerTick(true)).isZero();
    }

    private double allocatedPerTick(boolean held) {
        for (int warm = 0; warm < 100_000; warm++) {
            tick(held);
        }
        // the JVM allocates now and then itself, which the least of a few rounds leaves out
        long least = Long.MAX_VALUE;
        for (int round = 0; round < ROUNDS; round++) {
            long before = threads.getCurrentThreadAllocatedBytes();
            for (int tick = 0; tick < TICKS; tick++) {
                tick(held);
            }
            least = Math.min(least, threads.getCurrentThreadAllocatedBytes() - before);
        }
        return (double) least / TICKS;
    }

    private void tick(boolean held) {
        PacketCancelProcessor decisions = player.packetCancels();
        if (held) {
            decisions.startHold(++serial);
            decisions.cancelOrWait(MitigationType.ATTACK, Play.Serverbound.ATTACK, serial, serial);
            arrived();
        }
        decisions.cancelOrWait(MitigationType.ATTACK, Play.Serverbound.ATTACK, ++serial, serial);
        arrived();
        decisions.tickEnd(++serial, serial);
        arrived();
    }

    private void arrived() {
        packet.serial = serial;
        player.serverHold().arrived(attack, packet);
    }

    private static final class ServerHoldOfTheTest implements Hold {

        private boolean active;

        @Override
        public void release() {
            active = false;
        }

        @Override
        public boolean cancel(long serial) {
            return false;
        }

        @Override
        public boolean active() {
            return active;
        }
    }

    // a client's packet at the server's position
    private static final class Packet implements ListenContext {

        private final ServerHoldOfTheTest hold = new ServerHoldOfTheTest();
        private long serial;

        @Override
        public void cancel() {}

        @Override
        public Hold hold() {
            hold.active = true;
            return hold;
        }

        @Override
        public void sendAhead(ClientboundPacket packet) {}

        @Override
        public void sendBehind(ClientboundPacket packet) {}

        @Override
        public ProtocolUser user() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Origin origin() {
            return Origin.CLIENT;
        }

        @Override
        public long serial() {
            return serial;
        }

        @Override
        public long nanos() {
            return serial;
        }
    }
}
