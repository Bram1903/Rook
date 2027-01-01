/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.write;

import ac.rook.core.recording.bytes.ByteWriter;
import ac.rook.core.recording.file.FileEntries;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.batch.BatchIndex;
import ac.rook.core.recording.file.batch.IndexedBatch;
import ac.rook.core.recording.file.codec.DeflateCodec;
import ac.rook.core.recording.file.container.ContainerReader;
import ac.rook.core.recording.file.container.ContainerWriter;
import ac.rook.core.recording.file.container.record.EntriesBody;
import ac.rook.core.recording.file.read.FileScan;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

// closes a file whose server stopped before it did, after its last whole record
public final class UnclosedFile {

    private UnclosedFile() {}

    public static void close(Path path, FileRecord.End end) throws IOException {
        DeflateCodec deflate = new DeflateCodec();
        FileScan scan;
        try (ContainerReader file = ContainerReader.open(path)) {
            scan = FileScan.of(file, deflate);
        }
        FileRecord.Header header = scan.header();
        try (FileChannel file = FileChannel.open(path, StandardOpenOption.WRITE)) {
            file.truncate(scan.lastRecordEnd());
        }
        try (ContainerWriter out = ContainerWriter.append(
                new BufferedOutputStream(Files.newOutputStream(path, StandardOpenOption.APPEND)),
                scan.lastRecordEnd())) {
            FileTail tail =
                    new FileTail(EntriesBody.write(FileEntries.of(header), deflate), schemas(scan), index(scan));
            tail.write(out, end, deflate);
        }
    }

    private static List<ByteWriter> schemas(FileScan scan) {
        List<ByteWriter> bodies = new ArrayList<>();
        for (byte[] body : scan.schemaBodies()) {
            ByteWriter copy = new ByteWriter();
            copy.bytes(body);
            bodies.add(copy);
        }
        return bodies;
    }

    private static BatchIndex index(FileScan scan) {
        BatchIndex index = new BatchIndex();
        for (IndexedBatch batch : scan.batches()) {
            index.add(batch.start(), batch.header());
        }
        return index;
    }
}
