/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.container;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.file.container.record.Footer;
import ac.rook.core.recording.file.container.record.RecordKind;
import ac.rook.core.recording.file.container.record.StoredRecord;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;
import java.util.zip.CRC32C;

public final class ContainerReader implements AutoCloseable {

    private static final int MAX_HEAD_BYTES = Container.MARKER.length + 2 * 5;
    private static final int MAX_DAMAGED_MARKERS = 256; // each may cost a read of a whole body
    private static final int SEARCH_BYTES = 1 << 16;

    private final FileBytes file;
    private int damagedMarkers;

    private ContainerReader(FileBytes file) {
        this.file = file;
    }

    // the server stopped before the first record
    public static boolean isEmpty(Path path) throws IOException {
        return Files.size(path) <= Container.FIRST_RECORD;
    }

    public static boolean isOutdated(Path path) throws IOException {
        return version(path) < Container.VERSION;
    }

    public static boolean isNewer(Path path) throws IOException {
        return version(path) > Container.VERSION;
    }

    // that of this Rook where it is no recording, which fails once it is opened
    private static int version(Path path) throws IOException {
        try (InputStream file = Files.newInputStream(path)) {
            boolean recording = Arrays.equals(file.readNBytes(Container.MAGIC.length), Container.MAGIC);
            return recording ? file.read() : Container.VERSION;
        }
    }

    public static ContainerReader open(Path path) throws IOException {
        return open(FileBytes.of(path));
    }

    public static ContainerReader open(FileBytes file) throws IOException {
        try {
            ContainerReader reader = new ContainerReader(file);
            reader.start();
            return reader;
        } catch (IOException | RuntimeException failure) {
            file.close();
            throw failure;
        }
    }

    public long firstRecord() {
        return Container.FIRST_RECORD;
    }

    public long size() throws IOException {
        return file.size();
    }

    public Optional<Footer> end() throws IOException {
        int bytes = Container.MARKER.length + 1 + 1 + Footer.BYTES + Container.CHECKSUM_BYTES;
        return at(file.size() - bytes, RecordKind.END).map(record -> Footer.read(record.body()));
    }

    public Optional<StoredRecord> at(long start, int kind) throws IOException {
        return start < Container.FIRST_RECORD ? Optional.empty() : at(start).filter(record -> record.kind() == kind);
    }

    public Optional<StoredRecord> at(long start) throws IOException {
        byte[] head = bytes(start, MAX_HEAD_BYTES);
        int markerLength = Container.MARKER.length;
        if (head.length < markerLength || !Arrays.equals(head, 0, markerLength, Container.MARKER, 0, markerLength)) {
            return Optional.empty();
        }
        ByteReader in = new ByteReader(head, markerLength, head.length - markerLength);
        int kind;
        int length;
        try {
            kind = in.count(Integer.MAX_VALUE, "as a kind");
            length = in.count(Container.MAX_BODY_BYTES, "bytes in a record");
        } catch (IllegalStateException damaged) {
            return Optional.empty();
        }
        long bodyStart = start + in.position();
        byte[] body = bytes(bodyStart, length + Container.CHECKSUM_BYTES);
        if (body.length < length + Container.CHECKSUM_BYTES
                || checksum(head, in.position(), body, length) != storedChecksum(body, length)) {
            return Optional.empty();
        }
        return Optional.of(new StoredRecord(kind, start, bodyStart + body.length, Arrays.copyOf(body, length)));
    }

    public Optional<StoredRecord> next(long from) throws IOException {
        long searched = from;
        while (damagedMarkers < MAX_DAMAGED_MARKERS) {
            byte[] window = bytes(searched, SEARCH_BYTES);
            int last = window.length - Container.MARKER.length;
            if (last < 0) {
                return Optional.empty();
            }
            for (int index = 0; index <= last && damagedMarkers < MAX_DAMAGED_MARKERS; index++) {
                if (!isMarker(window, index)) {
                    continue;
                }
                Optional<StoredRecord> found = at(searched + index);
                if (found.isPresent()) {
                    return found;
                }
                damagedMarkers++;
            }
            searched += last + 1;
        }
        return Optional.empty();
    }

    @Override
    public void close() throws IOException {
        file.close();
    }

    private void start() throws IOException {
        byte[] start = bytes(0, Container.FIRST_RECORD);
        int magic = Container.MAGIC.length;
        if (start.length < Container.FIRST_RECORD || !Arrays.equals(start, 0, magic, Container.MAGIC, 0, magic)) {
            throw new DamagedRecordingException("Not a recording");
        }
        if (start[magic] != Container.VERSION) {
            throw new UnsupportedRecordingException("Unsupported recording version " + start[magic]);
        }
    }

    private byte[] bytes(long from, int count) throws IOException {
        int available = Math.clamp(file.size() - from, 0, count);
        ByteBuffer bytes = ByteBuffer.allocate(available);
        while (bytes.hasRemaining()) {
            if (file.read(bytes, from + bytes.position()) < 0) {
                return Arrays.copyOf(bytes.array(), bytes.position());
            }
        }
        return bytes.array();
    }

    private static boolean isMarker(byte[] window, int at) {
        for (int index = 0; index < Container.MARKER.length; index++) {
            if (window[at + index] != Container.MARKER[index]) {
                return false;
            }
        }
        return true;
    }

    private static int checksum(byte[] head, int headEnd, byte[] body, int length) {
        CRC32C checksum = new CRC32C();
        checksum.update(head, Container.MARKER.length, headEnd - Container.MARKER.length);
        checksum.update(body, 0, length);
        return (int) checksum.getValue();
    }

    private static int storedChecksum(byte[] body, int length) {
        int value = 0;
        for (int index = 0; index < Container.CHECKSUM_BYTES; index++) {
            value |= (body[length + index] & 0xFF) << index * Byte.SIZE;
        }
        return value;
    }
}
