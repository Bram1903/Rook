/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.upload;

import java.io.IOException;

// one thing to store, which may be tried again as a whole
public interface Upload {

    // false where there was nothing left to store
    boolean run() throws IOException;

    // the storage never takes this one
    void notAccepted(String cause);
}
