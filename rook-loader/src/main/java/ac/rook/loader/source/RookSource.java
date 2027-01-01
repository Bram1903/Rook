/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.source;

import java.io.IOException;
import java.util.Optional;

public interface RookSource {

    // throws where there is none, with a message for the server's owner
    AvailableJar find() throws IOException;

    // the file it always finds, which needs no request once it is stored
    default Optional<String> knownFile() {
        return Optional.empty();
    }
}
