/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.read;

import java.util.List;

public record ReadResult(List<Long> damagedAt, boolean closed) {

    public boolean whole() {
        return closed && damagedAt.isEmpty();
    }
}
