/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.container;

import java.io.IOException;

public final class UnsupportedRecordingException extends IOException {

    UnsupportedRecordingException(String message) {
        super(message);
    }
}
