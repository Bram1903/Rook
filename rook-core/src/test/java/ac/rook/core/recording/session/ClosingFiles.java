/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session;

import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.save.PluginSave;
import ac.rook.core.recording.save.RecordingFiles;
import ac.rook.protocol.user.ProtocolUser;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

final class ClosingFiles implements RecordingFiles {

    private final Path file;
    private final long nanos;
    private final List<ClosedRecording> closed = new CopyOnWriteArrayList<>();
    private volatile @Nullable PluginSave pluginSave;

    ClosingFiles(Path file, long nanos) {
        this.file = file;
        this.nanos = nanos;
    }

    List<ClosedRecording> closed() {
        return closed;
    }

    void pluginSaves(PluginSave save) {
        pluginSave = save;
    }

    @Override
    public Optional<PluginSave> pluginSave(ProtocolUser user) {
        return Optional.ofNullable(pluginSave);
    }

    @Override
    public Start start(ProtocolUser user) {
        return new Start(file, nanos, new LinkedHashMap<>());
    }

    @Override
    public Runnable end(ProtocolUser user, ClosedRecording recording) {
        return () -> closed.add(recording);
    }
}
