/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.bytes.ByteWriter;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.codec.Codec;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.codec.DeflateCodec;
import ac.rook.core.recording.file.write.batch.BatchWriter;
import ac.rook.core.recording.limit.LargePacketLimit;
import ac.rook.core.recording.limit.SessionLimit;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.save.SaveReason;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class RecordingLimitsTest {

    private static final long FILLED = 1_000_000_000L;
    private static final int FLOOD = 3_500;

    @TempDir
    Path folder;

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void endsARecordingTheWriterFellBehindOnAndSavesItWithAFlag(boolean flags) throws Exception {
        Stalled codec = new Stalled();
        RecordedConnection connection = new RecordedConnection(
                folder,
                Release.V26_4,
                new BatchWriter(codec, codec),
                new ConfigHolder(RookConfig.defaults(CheckRegistry.standard())));
        connection.loginIntoPlay(Release.V26_4);
        if (flags) {
            connection.flag(0);
        }
        PayloadType<byte[]> channel = PayloadType.bytes(new Identifier("rook", "large"));
        byte[] large = new byte[200_000];
        long started = System.nanoTime();
        for (int packet = 0; packet < 300; packet++) {
            connection.clientbound(Play.Clientbound.CUSTOM_PAYLOAD, payload -> payload.payload(channel, large));
        }
        long took = System.nanoTime() - started;
        codec.release();
        List<FileRecord> records = connection.close();

        assertThat(TimeUnit.NANOSECONDS.toSeconds(took)).isLessThan(30);
        assertThat(records.getLast()).isInstanceOf(FileRecord.End.class);
        assertThat(((FileRecord.End) records.getLast()).reason()).isEqualTo("writing to the disk is too slow");
        assertThat(connection.closed())
                .extracting(ClosedRecording::reason)
                .containsExactly(flags ? SaveReason.FLAGGED : null);
    }

    @Test
    void endsARecordingAtTwelveHours() throws Exception {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.loginIntoPlay(Release.V26_4);
        connection.advanceTo(RecordedConnection.OPENED + SessionLimit.MAX_NANOS);
        connection.clientbound(Play.Clientbound.SET_HEALTH, health -> health.health(20.0F));
        connection.clientbound(Play.Clientbound.SET_HEALTH, health -> health.health(19.0F));
        List<FileRecord> records = connection.close();

        assertEnd(records, RecordedConnection.OPENED + SessionLimit.MAX_NANOS, "reached 12 hours");
    }

    @Test
    void goesOnAMinuteAfterItsLastFlagPastTheBound() throws Exception {
        long reached = RecordedConnection.OPENED + SessionLimit.MAX_NANOS;
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.loginIntoPlay(Release.V26_4);
        connection.flag(reached - 20_000_000_000L);
        connection.advanceTo(reached);
        health(connection);
        connection.advanceTo(reached + 30_000_000_000L);
        health(connection);
        connection.advanceTo(reached + 40_000_000_000L);
        health(connection);
        List<FileRecord> records = connection.close();

        assertEnd(records, reached + 40_000_000_000L, "reached 12 hours");
        assertThat(RecordingSessionTest.packets(records).getLast().nanos()).isEqualTo(reached + 30_000_000_000L);
    }

    @Test
    void goesOnAMinuteAfterTheBoundWhereItFlagsPastIt() throws Exception {
        long reached = RecordedConnection.OPENED + SessionLimit.MAX_NANOS;
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.loginIntoPlay(Release.V26_4);
        connection.flag(reached - 10_000_000_000L);
        connection.advanceTo(reached);
        health(connection);
        connection.flag(reached + 40_000_000_000L);
        connection.advanceTo(reached + 59_000_000_000L);
        health(connection);
        connection.advanceTo(reached + 60_000_000_000L);
        health(connection);
        List<FileRecord> records = connection.close();

        assertEnd(records, reached + 60_000_000_000L, "reached 12 hours");
    }

    @Test
    void endsEveryOpenRecordingWithTheReasonItIsGiven() throws Exception {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.loginIntoPlay(Release.V26_4);
        connection.recordings().end("Rook disabled");
        List<FileRecord> records = connection.close();

        assertThat(records.getLast()).isInstanceOf(FileRecord.End.class);
        assertThat(((FileRecord.End) records.getLast()).reason()).isEqualTo("Rook disabled");
    }

    // a punishment after it is on no recording
    @Test
    void savesAFullRecordingInWhichThePlayerFlagged() throws Exception {
        List<FileRecord> records = fill(true, SaveReason.FLAGGED);

        assertEnd(records, FILLED + SessionLimit.AFTER_DETECTION_NANOS, SessionLimit.FULL);
    }

    @Test
    void savesNoFullRecordingWithoutAFlag() throws Exception {
        fill(false, null);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void savesARecordingTheLimitOfAllOpenRecordingsStopsWhereThePlayerFlagged(boolean flags) throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        RecordedConnection connection = new RecordedConnection(
                folder,
                Release.V26_4,
                new Codecs(Optional.empty()),
                new ConfigHolder(RookConfig.of(standard, Map.of("recordings.max-open-size-mb", "0"))));
        connection.loginIntoPlay(Release.V26_4);
        if (flags) {
            connection.flag(0);
        }
        health(connection);
        while (written(connection) == 0) {
            Thread.sleep(1);
        }
        connection.recordings().checkLimits(Long.MAX_VALUE);
        List<FileRecord> records = connection.close();

        assertThat(((FileRecord.End) records.getLast()).reason())
                .isEqualTo("all running recordings together reached 0 MiB");
        assertThat(connection.closed())
                .extracting(ClosedRecording::reason)
                .containsExactly(flags ? SaveReason.FLAGGED : null);
    }

    // more than a server takes in 7 seconds, on a channel of which the contents are written
    @Test
    void leavesOutLargePacketsOfTheClientPastTheLimitAndNoMovement() throws Exception {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.loginIntoPlay(Release.V26_4);
        Random random = new Random(1);
        for (int packet = 0; packet < FLOOD; packet++) {
            byte[] junk = new byte[30_000];
            random.nextBytes(junk);
            connection.serverbound(Play.Serverbound.CUSTOM_PAYLOAD, payload -> payload.payload("minecraft:junk", junk));
            connection.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        }
        long written = written(connection);
        List<FileRecord> records = connection.close();
        List<FileRecord.Packet> packets = RecordingSessionTest.packets(records);

        assertThat(written).isLessThan(LargePacketLimit.MAX_BYTES + (1 << 20));
        assertThat(((FileRecord.End) records.getLast()).reason()).doesNotContain("reached", "behind");
        assertThat(packets.stream().filter(packet -> packet.name().equals("minecraft:client_tick_end")))
                .hasSize(FLOOD);
        assertThat(packets.stream().filter(FileRecord.Packet::redacted))
                .hasSize(FLOOD - LargePacketLimit.MAX_BYTES / 30_016);
    }

    private List<FileRecord> fill(boolean flags, @Nullable SaveReason savedFor) throws Exception {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.loginIntoPlay(Release.V26_4);
        connection.advanceTo(FILLED);
        if (flags) {
            connection.flag(FILLED);
        }
        PayloadType<byte[]> channel = PayloadType.bytes(new Identifier("rook", "large"));
        Random random = new Random(1);
        byte[] large = new byte[1_000_000];
        for (long sent = 0; written(connection) < SessionLimit.MAX_BYTES; sent += large.length) {
            random.nextBytes(large);
            connection.clientbound(Play.Clientbound.CUSTOM_PAYLOAD, payload -> payload.payload(channel, large));
            while (written(connection) < sent) {
                Thread.sleep(1);
            }
        }
        connection.advanceTo(FILLED + SessionLimit.AFTER_DETECTION_NANOS);
        health(connection);
        health(connection);
        List<FileRecord> records = connection.close();

        assertThat(connection.closed()).extracting(ClosedRecording::reason).containsExactly(savedFor);
        return records;
    }

    private static long written(RecordedConnection connection) {
        long[] written = new long[1];
        connection.onSession(session -> written[0] = session.written());
        return written[0];
    }

    private static void assertEnd(List<FileRecord> records, long nanos, String reason) {
        FileRecord.End end = (FileRecord.End) records.getLast();
        assertThat(end.nanos()).isEqualTo(nanos);
        assertThat(end.reason()).isEqualTo(reason);
    }

    private static void health(RecordedConnection connection) {
        connection.clientbound(Play.Clientbound.SET_HEALTH, health -> health.health(20.0F));
    }

    private static final class Stalled implements Codec {

        private final DeflateCodec deflate = new DeflateCodec();
        private final CountDownLatch released = new CountDownLatch(1);

        void release() {
            released.countDown();
        }

        @Override
        public int id() {
            return deflate.id();
        }

        @Override
        public String name() {
            return deflate.name();
        }

        @Override
        public int compress(byte[] raw, int length, ByteWriter out) {
            try {
                released.await();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
            return deflate.compress(raw, length, out);
        }

        @Override
        public byte[] decompress(ByteReader compressed, int rawLength) {
            return deflate.decompress(compressed, rawLength);
        }
    }
}
