/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage;

import ac.rook.core.RookLogger;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.plugin.recording.open.WorkFolder;
import ac.rook.plugin.recording.storage.layout.ObjectRecordingStore;
import ac.rook.plugin.recording.storage.local.LocalStorage;
import ac.rook.plugin.recording.storage.shared.RegisteredStore;
import ac.rook.plugin.recording.storage.shared.SharedStorage;
import ac.rook.plugin.recording.storage.shared.UnavailableStore;
import ac.rook.plugin.storage.config.StorageConfig;
import ac.rook.plugin.storage.failure.StorageFailure;
import ac.rook.plugin.storage.object.folder.MountedObjects;
import ac.rook.plugin.storage.object.s3.S3Objects;

import java.nio.file.Path;
import java.util.Optional;

// creates the storage that storage.yml names
public record StorageFactory(
        ConfigHolder config, RecordingReader reader, RegisteredStore registered, StorageListener listener) {

    public RecordingStorage create(StorageConfig storage, Path root, WorkFolder work) {
        return shared(storage)
                .<RecordingStorage>map(store -> new SharedStorage(work, store, config, reader, listener))
                .orElseGet(() -> new LocalStorage(root, work, config, reader, listener));
    }

    // empty for the one of this server alone
    Optional<RecordingStore> shared(StorageConfig storage) {
        if (storage.type().isEmpty()) {
            return Optional.of(new UnavailableStore(StorageFailure.DENIED, "storage.yml has errors"));
        }
        return switch (storage.type().get()) {
            case LOCAL -> Optional.empty();
            case FOLDER -> Optional.of(new ObjectRecordingStore(new MountedObjects(Path.of(storage.folder())), reader));
            case S3 -> Optional.of(bucket(storage));
            case PLUGIN -> Optional.of(registered);
        };
    }

    private RecordingStore bucket(StorageConfig storage) {
        if (storage.s3().unencrypted()) {
            RookLogger.LOG.warn("s3.endpoint uses http instead of https, so recordings are sent without encryption");
        }
        try {
            return new ObjectRecordingStore(new S3Objects(storage.s3()), reader);
        } catch (IllegalArgumentException invalid) {
            return new UnavailableStore(StorageFailure.DENIED, "s3.endpoint in storage.yml is not a valid URL");
        }
    }
}
