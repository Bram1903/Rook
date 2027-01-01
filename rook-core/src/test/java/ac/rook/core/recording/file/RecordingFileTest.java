/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file;

import ac.rook.core.recording.bytes.ByteWriter;
import ac.rook.core.recording.event.EventFields;
import ac.rook.core.recording.event.FieldType;
import ac.rook.core.recording.file.batch.BatchMark;
import ac.rook.core.recording.file.batch.IndexedBatch;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.container.ContainerWriter;
import ac.rook.core.recording.file.read.ReadResult;
import ac.rook.core.recording.file.read.RecordingEnds;
import ac.rook.core.recording.file.read.RecordingFile;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.file.write.RecordingFileWriter;
import ac.rook.core.recording.file.write.batch.BatchWriter;
import ac.rook.core.recording.row.Descriptions;
import ac.rook.core.recording.row.RowBlock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.SequencedMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RecordingFileTest {

    private static final int STEP = 1_000;
    private static final int LARGE = 600;
    private static final long START = 5_000_000;
    private static final PacketNames NAMES = (_, clientbound, id) ->
            clientbound && id == 1 ? "minecraft:set_health" : !clientbound && id == 2 ? "minecraft:attack" : "";

    private final Codecs codecs = new Codecs(Optional.empty());
    private final RecordingReader reader = new RecordingReader(codecs);

    @TempDir
    Path folder;

    // every later build reads this file, so it is never written again and records() stays as it is
    @Test
    void readsTheReferenceFile() throws Exception {
        Path reference = Path.of(getClass().getResource("reference.rook").toURI());

        assertThat(read(reference))
                .usingRecursiveFieldByFieldElementComparator()
                .isEqualTo(records());
    }

    @Test
    void readsBackWhatWasWritten() throws IOException {
        Path file = write(records());

        assertThat(reader.read(file, _ -> {}).whole()).isTrue();
        assertThat(read(file)).usingRecursiveFieldByFieldElementComparator().isEqualTo(records());
    }

    @Test
    void readsTheRestOfADamagedFile() throws IOException {
        Path file = write(records());
        List<IndexedBatch> batches = reader.index(file);
        byte[] bytes = Files.readAllBytes(file);
        bytes[(int) batches.get(1).start() + 40] ^= 4;
        Files.write(file, bytes);

        List<FileRecord> read = new ArrayList<>();
        ReadResult reading = reader.read(file, read::add);

        assertThat(reading.closed()).isTrue();
        assertThat(reading.damagedAt()).contains(batches.get(1).start());
        assertThat(read).hasSizeBetween(records().size() / 2, records().size() - 1);
        assertThat(read.getLast()).isEqualTo(records().getLast());
    }

    @Test
    void readsACutOffFileUpToTheCut() throws IOException {
        Path file = write(records());
        long cut = reader.index(file).getLast().start() + 20;
        Files.write(file, Arrays.copyOf(Files.readAllBytes(file), (int) cut));

        List<FileRecord> read = new ArrayList<>();
        ReadResult reading = reader.read(file, read::add);

        assertThat(reading).isEqualTo(new ReadResult(List.of(), false));
        assertThat(read)
                .hasSizeGreaterThan(records().size() / 2)
                .usingRecursiveFieldByFieldElementComparator()
                .isEqualTo(records().subList(0, read.size()));
        assertThat(reader.ends(file).header()).isPresent();
        assertThat(reader.ends(file).end()).isEmpty();
    }

    @Test
    void aListReadsTheFirstAndTheLastRecordAndWhatEachBatchHolds() throws IOException {
        Path file = write(records());

        RecordingEnds ends = reader.ends(file);

        assertThat(ends.header()).contains((FileRecord.Header) records().getFirst());
        assertThat(ends.end()).contains((FileRecord.End) records().getLast());
        List<IndexedBatch> batches = reader.index(file);
        assertThat(batches).hasSizeGreaterThan(2);
        assertThat(batches.getFirst().header().has(BatchMark.HIT)).isTrue();
        assertThat(batches.getFirst().header().has(BatchMark.CHAT)).isFalse();
    }

    @Test
    void readsBatchesInAnyOrder() throws IOException {
        Path file = write(records());

        assertThat(fromTheLastBatch(file))
                .usingRecursiveFieldByFieldElementComparator()
                .isEqualTo(events(read(file)));
    }

    @Test
    void losesOnlyWhatIsDamagedOrCutOff() throws IOException {
        Path file = write(records());
        List<IndexedBatch> batches = reader.index(file);
        byte[] whole = Files.readAllBytes(file);
        byte[] damaged = whole.clone();
        damaged[(int) batches.get(1).start() + 40] ^= 4;
        byte[] cut = Arrays.copyOf(whole, (int) batches.getLast().start() + 20);
        List<FileRecord> withoutTheSecond = eventsWithout(file, 1);
        List<FileRecord> withoutTheLast = eventsWithout(file, batches.size() - 1);

        assertHolds(Files.write(file, damaged), withoutTheSecond);
        assertHolds(Files.write(file, cut), withoutTheLast);
    }

    @Test
    void skipsARecordOfALaterBuild() throws IOException {
        Path file = write(records());
        try (ContainerWriter later =
                ContainerWriter.append(Files.newOutputStream(file, StandardOpenOption.APPEND), 0)) {
            later.record(99, new ByteWriter());
        }

        assertThat(read(file)).hasSameSizeAs(records());
    }

    @Test
    void stopsOnATimeTheClockDoesNotHave() {
        List<FileRecord> records = records();
        records.add(1, new FileRecord.ServerTick(START + 1, false));

        assertThatThrownBy(() -> write(records)).isInstanceOf(IllegalStateException.class);
    }

    private void assertHolds(Path file, List<FileRecord> events) throws IOException {
        assertThat(events(read(file)))
                .usingRecursiveFieldByFieldElementComparator()
                .isEqualTo(events);
        assertThat(fromTheLastBatch(file))
                .usingRecursiveFieldByFieldElementComparator()
                .isEqualTo(events);
    }

    // a payload that repeats is in the file once, so later packets that repeat a lost one are lost too
    private List<FileRecord> eventsWithout(Path path, int damaged) throws IOException {
        List<FileRecord> read = new ArrayList<>();
        try (RecordingFile file = reader.open(path)) {
            for (int batch = 0; batch < damaged; batch++) {
                read.addAll(file.records(batch));
            }
            List<FileRecord> gone = file.records(damaged);
            for (int batch = damaged + 1; batch < file.batches(); batch++) {
                file.records(batch).stream()
                        .filter(record -> !repeatsOneOf(gone, record))
                        .forEach(read::add);
            }
        }
        return events(read);
    }

    private static boolean repeatsOneOf(List<FileRecord> records, FileRecord record) {
        return record instanceof FileRecord.Packet repeated
                && repeated.bytes().length == LARGE
                && records.stream()
                        .anyMatch(each -> each instanceof FileRecord.Packet packet
                                && Arrays.equals(packet.bytes(), repeated.bytes()));
    }

    private List<FileRecord> fromTheLastBatch(Path path) throws IOException {
        List<FileRecord> read = new ArrayList<>();
        try (RecordingFile file = reader.open(path)) {
            for (int batch = file.batches() - 1; batch >= 0; batch--) {
                read.addAll(0, file.records(batch));
            }
        }
        return read;
    }

    private static List<FileRecord> events(List<FileRecord> records) {
        return records.stream()
                .filter(record -> !(record instanceof FileRecord.Header) && !(record instanceof FileRecord.End))
                .toList();
    }

    private List<FileRecord> read(Path file) throws IOException {
        List<FileRecord> read = new ArrayList<>();
        reader.read(file, read::add);
        return read;
    }

    private Path write(List<FileRecord> records) throws IOException {
        Path path = folder.resolve("session.rook");
        BatchWriter batches = new BatchWriter(codecs.writing(), codecs.fast());
        FileRecord.Header header = (FileRecord.Header) records.getFirst();
        try (RecordingFileWriter file =
                RecordingFileWriter.start(Files.newOutputStream(path), header, NAMES, batches)) {
            Descriptions descriptions = new Descriptions();
            RowBlock block = new RowBlock(new byte[1024], descriptions);
            for (FileRecord record : records) {
                if (!write(record, block)) {
                    file.write(block.rows());
                    block = new RowBlock(new byte[1024], descriptions);
                    write(record, block);
                }
            }
            file.write(block.rows());
            file.end((FileRecord.End) records.getLast());
        }
        return path;
    }

    private static boolean write(FileRecord record, RowBlock block) {
        long nanos = record.nanos();
        return switch (record) {
            case FileRecord.Packet packet -> write(packet, block);
            case FileRecord.ServerTick tick -> block.event(nanos, FileRecord.ServerTick.TYPE, tick);
            case FileRecord.Note note -> block.event(nanos, FileRecord.Note.TYPE, note);
            case FileRecord.Event event -> block.event(nanos, event.fields().type(event.name()), event.fields());
            case FileRecord.Header _, FileRecord.End _ -> true;
        };
    }

    private static boolean write(FileRecord.Packet packet, RowBlock block) {
        byte[] phase = packet.phase().getBytes(StandardCharsets.UTF_8);
        byte[] origin = packet.origin().getBytes(StandardCharsets.UTF_8);
        byte[] bytes = packet.bytes();
        int at = block.packet(packet.nanos(), packet.flags(), phase, packet.serial(), origin, bytes.length);
        if (at == RowBlock.DOES_NOT_FIT) {
            return false;
        }
        System.arraycopy(bytes, 0, block.bytes(), at, bytes.length);
        return true;
    }

    private static List<FileRecord> records() {
        SequencedMap<String, String> header = new LinkedHashMap<>();
        header.put("rook.version", "2.0.0");
        header.put("clock.step", Integer.toString(STEP));
        header.put("clock.nano", Long.toString(START));
        List<FileRecord> records = new ArrayList<>();
        records.add(new FileRecord.Header(START, header));
        for (int index = 0; index < 120; index++) {
            long nanos = START + index * 50_000_000L;
            records.add(new FileRecord.ServerTick(nanos, false));
            // a health, an attack, an id with no name, an id longer than it has to be, none at all and a large one
            records.add(packet(nanos - STEP, "minecraft:set_health", 1, index, "server", 1, index, 0, 0, 0));
            records.add(packet(nanos + STEP, "minecraft:attack", 0, index, "client", 2, 7));
            records.add(packet(nanos + STEP, "", 0, 1_000 + index * 3, "client", 3, index));
            records.add(packet(nanos + 2 * STEP, "", 3, index + 40, "Other", 0x81, 0, index));
            records.add(packet(nanos + 2 * STEP, "", 9, index + 41, "server"));
            records.add(large(nanos + 3 * STEP, index));
            records.add(new FileRecord.ServerTick(nanos + 4 * STEP, true));
        }
        long last = START + 6_000_000_000L;
        records.add(new FileRecord.Event(last, "played", fields(header, last)));
        records.add(new FileRecord.Note(last + STEP, header));
        SequencedMap<String, String> summary = new LinkedHashMap<>();
        summary.put("summary.mitigations", "3");
        records.add(new FileRecord.End(last + 2 * STEP, "closed by client", summary));
        return records;
    }

    // every fourth payload is the one before the last again
    private static FileRecord large(long nanos, int index) {
        byte[] bytes = new byte[LARGE];
        Arrays.fill(bytes, (byte) (index % 4 == 3 ? index - 2 : index));
        bytes[0] = 1;
        return new FileRecord.Packet(nanos, "minecraft:set_health", 1, "play", index + 42, "server", bytes);
    }

    private static FileRecord packet(long nanos, String name, int flags, long serial, String origin, int... bytes) {
        byte[] packet = new byte[bytes.length];
        for (int index = 0; index < bytes.length; index++) {
            packet[index] = (byte) bytes[index];
        }
        return new FileRecord.Packet(nanos, name, flags, "play", serial, origin, packet);
    }

    private static EventFields fields(SequencedMap<String, String> entries, long nanos) {
        SequencedMap<String, EventFields.Value> fields = new LinkedHashMap<>();
        fields.put("id", new EventFields.Value(FieldType.NUMBER, -4L));
        fields.put("ends", new EventFields.Value(FieldType.TIME, nanos + 1_000_000_000L));
        fields.put("strength", new EventFields.Value(FieldType.DECIMAL, 0.75));
        fields.put("cancelled", new EventFields.Value(FieldType.BOOL, true));
        fields.put("reason", new EventFields.Value(FieldType.TEXT, "é, 世 and \uD83D\uDE00"));
        fields.put("facts", new EventFields.Value(FieldType.ENTRIES, entries));
        return new EventFields(fields);
    }
}
