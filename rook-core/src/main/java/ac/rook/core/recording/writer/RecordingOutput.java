/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.writer;

import ac.rook.core.RookLogger;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.PacketNames;
import ac.rook.core.recording.file.write.RecordingFileWriter;
import ac.rook.core.recording.row.RowBlock;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

// writes one recording to its file. A failure ends this recording and no other
public final class RecordingOutput {

    public static final String WRITER_BEHIND = "writing to the disk is too slow";

    private final RecordingWriter writer;

    @Getter
    private final Path path;

    private final QueuedBytes queued = new QueuedBytes();

    private @Nullable RecordingFileWriter file;
    private boolean cutOff;

    @Getter
    private volatile long written;

    @Getter
    private volatile boolean failed;

    RecordingOutput(RecordingWriter writer, Path path) {
        this.writer = writer;
        this.path = path;
    }

    public boolean write(RowBlock block, boolean requested) {
        return write(block, QueuedBytes.ONE_RECORDING, requested ? QueuedBytes.REQUESTED : QueuedBytes.AUTOMATIC);
    }

    public void end(RowBlock last, FileRecord.End end, Runnable whenClosed) {
        boolean lastFits = last.isEmpty() || write(last, QueuedBytes.LAST, QueuedBytes.LAST);
        FileRecord.End written =
                lastFits || failed ? end : new FileRecord.End(end.nanos(), WRITER_BEHIND, end.summary());
        writer.queue(() -> {
            guarded(() -> writeEnd(written));
            closeFile();
            guarded(whenClosed::run);
        });
    }

    void fail() {
        failed = true;
    }

    void openFile(FileRecord.Header header, PacketNames names) {
        guarded(() -> {
            Files.createDirectories(path.getParent());
            OutputStream stream = Files.newOutputStream(path, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            try {
                file = RecordingFileWriter.start(new BufferedOutputStream(stream), header, names, writer.batches());
            } catch (Throwable failure) {
                stream.close();
                throw failure;
            }
            writer.opened(this);
            written = file.written();
        });
    }

    void closeFile() {
        RecordingFileWriter writing = file;
        file = null;
        writer.closed(this);
        if (writing != null) {
            guarded(writing::close);
        }
    }

    private boolean write(RowBlock block, long maxOwn, long maxQueued) {
        int bytes = block.bytes().length;
        if (failed || !queued.add(bytes, maxOwn)) {
            return false;
        }
        if (!writer.admit(block, maxQueued)) {
            queued.remove(bytes);
            return false;
        }
        return writer.queue(() -> writeBlock(block));
    }

    private void writeBlock(RowBlock block) {
        try {
            RecordingFileWriter writing = file;
            if (writing != null && !failed) {
                guarded(() -> writing.write(block.rows()));
                written = writing.written();
            }
        } finally {
            queued.remove(block.bytes().length);
            writer.written(block);
        }
    }

    // also after a failure, unless it left half a record at the end of the file
    private void writeEnd(FileRecord.End end) throws IOException {
        if (file != null && !cutOff) {
            file.end(end);
        }
    }

    private void guarded(Step step) {
        try {
            step.run();
        } catch (Throwable failure) {
            failed = true;
            cutOff |= failure instanceof IOException;
            RookLogger.LOG.warn("Failed to write recording {}: {}", path.getFileName(), failure.toString());
        }
    }

    private interface Step {

        void run() throws IOException;
    }
}
