/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.source;

import java.io.IOException;
import java.io.InputStream;

// file is what the loader stores its jar as
public record AvailableJar(String file, String sha512, Content content) {

    public interface Content {

        InputStream open() throws IOException;
    }
}
