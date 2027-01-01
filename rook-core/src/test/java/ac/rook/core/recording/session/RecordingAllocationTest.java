/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.event.recording.RecordedPacket;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RecordingAllocationTest {

    private static final int PACKET = 100;
    private static final int WINDOW = 500;
    private static final int WINDOWS = 40;
    private static final byte[] BYTES = new byte[PACKET];

    @TempDir
    Path folder;

    @Test
    void copiesAPacketWholeIntoTheBlockWithoutAllocating() throws Exception {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.loginIntoPlay(Release.V26_4);
        RecordingSession session = (RecordingSession) connection.player().recording();
        SessionRecorder recorder = new SessionRecorder(() -> session, () -> true);
        Copied packet = new Copied();

        int withoutAllocation = windowsWithoutAllocation(() -> recorder.packet(packet));

        assertThat(session.recording()).isTrue();
        connection.close();
        assertThat(withoutAllocation).isGreaterThanOrEqualTo(WINDOWS / 2);
    }

    @Test
    void writesAnEventIntoTheBlockWithoutAllocating() throws Exception {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.loginIntoPlay(Release.V26_4);
        RecordingSession session = (RecordingSession) connection.player().recording();
        long nanos = RecordedConnection.OPENED + 1_000;
        Slowed slowed = new Slowed(4, "attack", 0.5, nanos + 200_000_000, true);

        int withoutAllocation = windowsWithoutAllocation(() -> session.event(Slowed.TYPE, slowed, nanos));

        assertThat(session.recording()).isTrue();
        List<FileRecord> records = connection.close();
        assertThat(withoutAllocation).isGreaterThanOrEqualTo(WINDOWS / 2);
        FileRecord.Event read = records.stream()
                .filter(FileRecord.Event.class::isInstance)
                .map(FileRecord.Event.class::cast)
                .findFirst()
                .orElseThrow();
        assertThat(read.is(Slowed.TYPE)).isTrue();
        assertThat(Slowed.TYPE.describe(slowed))
                .isEqualTo("slowed: id 4, action attack, strength 0.5, ends 200006000, extended true")
                .isEqualTo(read.fields().type(read.name()).describe(read.fields()));
    }

    private static int windowsWithoutAllocation(Runnable task) {
        com.sun.management.ThreadMXBean threads = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        for (int warm = 0; warm < 50_000; warm++) {
            task.run();
        }
        int withoutAllocation = 0;
        long most = 0;
        for (int window = 0; window < WINDOWS; window++) {
            long before = threads.getCurrentThreadAllocatedBytes();
            for (int index = 0; index < WINDOW; index++) {
                task.run();
            }
            long allocated = threads.getCurrentThreadAllocatedBytes() - before;
            most = Math.max(most, allocated);
            if (allocated == 0) {
                withoutAllocation++;
            }
        }
        System.out.println("Windows of " + WINDOW + " without allocation: " + withoutAllocation + " of " + WINDOWS
                + ", the most a window allocated: " + most + " bytes");
        return withoutAllocation;
    }

    private record Slowed(int id, String action, double strength, long ends, boolean extended) {

        static final EventType<Slowed> TYPE = EventType.of(
                "slowed",
                Field.number("id", Slowed::id),
                Field.text("action", Slowed::action),
                Field.decimal("strength", Slowed::strength),
                Field.time("ends", Slowed::ends),
                Field.bool("extended", Slowed::extended));
    }

    private static final class Copied implements RecordedPacket {

        @Override
        public PacketType<?> type() {
            return Play.Clientbound.SET_HEALTH;
        }

        @Override
        public int length() {
            return PACKET;
        }

        @Override
        public void copyTo(byte[] destination, int offset) {
            System.arraycopy(BYTES, 0, destination, offset, PACKET);
        }

        @Override
        public int changedLength() {
            return -1;
        }

        @Override
        public void copyChangedTo(byte[] destination, int offset) {
            throw new IllegalStateException("Not changed");
        }

        @Override
        public <P extends Packet> P read(PacketType<P> type) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean cancelled() {
            return false;
        }

        @Override
        public ProtocolUser user() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Origin origin() {
            return Origin.SERVER;
        }

        @Override
        public long serial() {
            return 1_000;
        }

        @Override
        public long nanos() {
            return RecordedConnection.OPENED + 1_000;
        }
    }
}
