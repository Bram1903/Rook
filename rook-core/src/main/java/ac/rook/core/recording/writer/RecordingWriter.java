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
import ac.rook.core.recording.file.codec.Codec;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.write.batch.BatchWriter;
import ac.rook.core.recording.row.BlockPool;
import ac.rook.core.recording.row.RowBlock;
import lombok.AccessLevel;
import lombok.Getter;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

// the one thread that builds, compresses and writes the files of every recording
public final class RecordingWriter implements AutoCloseable {

    private static final long CLOSE_MILLIS = 5_000;
    private static final long POLL_MILLIS = 100;

    @Getter(AccessLevel.PACKAGE)
    private final BatchWriter batches;

    private final LinkedBlockingQueue<Runnable> tasks = new LinkedBlockingQueue<>();
    private final QueuedBytes queued = new QueuedBytes();

    @Getter
    private final BlockPool blocks = new BlockPool();

    private final Set<RecordingOutput> open = new HashSet<>();
    private final Thread thread;
    private volatile boolean closing;
    private volatile boolean stopped;

    private RecordingWriter(BatchWriter batches) {
        this.batches = batches;
        this.thread = Thread.ofPlatform().name("Rook Recording Writer").daemon().unstarted(this::run);
    }

    public static RecordingWriter start(Codecs codecs) {
        return start(new BatchWriter(codecs.writing(), codecs.fast()));
    }

    public static RecordingWriter start(BatchWriter batches) {
        RecordingWriter writer = new RecordingWriter(batches);
        writer.thread.start();
        return writer;
    }

    public Codec codec() {
        return batches.codec();
    }

    public RecordingOutput open(Path path, FileRecord.Header header, PacketNames names) {
        RecordingOutput output = new RecordingOutput(this, path);
        if (closing || !queue(() -> output.openFile(header, names))) {
            output.fail();
        }
        return output;
    }

    @Override
    public void close() {
        closing = true;
        try {
            thread.join(CLOSE_MILLIS);
            if (thread.isAlive()) {
                thread.interrupt();
                thread.join(CLOSE_MILLIS);
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    // runs on the writing thread. False once that has stopped, so nothing piles up
    public boolean queue(Runnable task) {
        if (stopped) {
            return false;
        }
        tasks.add(task);
        if (stopped) {
            tasks.clear();
            return false;
        }
        return true;
    }

    boolean admit(RowBlock block, long maxQueued) {
        return !stopped && queued.add(block.bytes().length, maxQueued);
    }

    void written(RowBlock block) {
        byte[] bytes = block.bytes();
        queued.remove(bytes.length);
        blocks.release(bytes);
    }

    void opened(RecordingOutput output) {
        open.add(output);
    }

    void closed(RecordingOutput output) {
        open.remove(output);
    }

    private void run() {
        try {
            while (!closing || !open.isEmpty() || !tasks.isEmpty()) {
                Runnable task = tasks.poll(POLL_MILLIS, TimeUnit.MILLISECONDS);
                if (task != null) {
                    run(task);
                }
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } finally {
            stopped = true;
            tasks.clear();
            for (RecordingOutput output : List.copyOf(open)) {
                output.closeFile();
            }
        }
    }

    private static void run(Runnable task) {
        try {
            task.run();
        } catch (Throwable failure) {
            RookLogger.LOG.warn("Failed to write a recording: {}", failure.toString());
        }
    }
}
