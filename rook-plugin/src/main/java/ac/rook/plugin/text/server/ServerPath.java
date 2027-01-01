/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.text.server;

import java.nio.file.Path;

// a path from the folder of the server, as its owner looks for it
public final class ServerPath {

    private ServerPath() {}

    public static String text(Path file) {
        Path folder = Path.of("").toAbsolutePath();
        Path absolute = file.toAbsolutePath();
        return (absolute.startsWith(folder) ? folder.relativize(absolute) : absolute).toString();
    }
}
