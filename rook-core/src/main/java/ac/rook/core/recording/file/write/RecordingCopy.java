/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.write;

import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.read.ReadResult;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.file.write.batch.BatchWriter;
import org.jspecify.annotations.Nullable;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.UnaryOperator;

public final class RecordingCopy {

    private final Codecs codecs;
    private final RecordingReader reader;

    public RecordingCopy(Codecs codecs) {
        this.codecs = codecs;
        this.reader = new RecordingReader(codecs);
    }

    // fails for a damaged one, since the copy would look whole
    public void write(Path from, Path to, UnaryOperator<FileRecord> change) throws IOException {
        try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(to))) {
            Copying copying = new Copying(out, change);
            ReadResult read = reader.read(from, copying::accept);
            copying.finish();
            if (!read.damagedAt().isEmpty()) {
                throw new IOException("the recording is damaged");
            }
        } catch (UncheckedIOException failure) {
            throw failure.getCause();
        }
    }

    private final class Copying {

        private final OutputStream out;
        private final UnaryOperator<FileRecord> change;
        private final CopiedNames names = new CopiedNames();

        private @Nullable RecordWriter records;

        private Copying(OutputStream out, UnaryOperator<FileRecord> change) {
            this.out = out;
            this.change = change;
        }

        private void accept(FileRecord record) {
            try {
                write(change.apply(record));
            } catch (IOException failure) {
                throw new UncheckedIOException(failure);
            }
        }

        private void write(FileRecord record) throws IOException {
            if (record instanceof FileRecord.Header header) {
                BatchWriter batches = new BatchWriter(codecs.writing(), codecs.fast());
                records = new RecordWriter(RecordingFileWriter.start(out, header, names, batches));
                return;
            }
            if (record instanceof FileRecord.Packet packet) {
                names.add(packet);
            }
            started().write(record);
        }

        private void finish() throws IOException {
            started().flush();
        }

        private RecordWriter started() {
            return Objects.requireNonNull(records);
        }
    }
}
