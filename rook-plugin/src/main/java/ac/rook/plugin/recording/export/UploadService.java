/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.export;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;

// where a file gets an address that anybody can download it from
public interface UploadService {

    int DAYS = 7; // it stays there

    URI upload(Path file) throws IOException, InterruptedException;
}
