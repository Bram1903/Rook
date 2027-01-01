/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object;

import java.time.Instant;

public record ObjectInfo(String key, long bytes, Instant modified) {

    public String name() {
        return key.substring(key.lastIndexOf('/') + 1);
    }
}
