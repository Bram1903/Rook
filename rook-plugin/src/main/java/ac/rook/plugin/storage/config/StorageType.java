/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.config;

import java.util.Locale;
import java.util.Optional;

public enum StorageType {
    LOCAL,
    FOLDER,
    S3,
    PLUGIN;

    static Optional<StorageType> of(String word) {
        for (StorageType type : values()) {
            if (type.name().toLowerCase(Locale.ROOT).equals(word)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
