/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.text;

import java.util.Locale;

public final class FileSize {

    public static final long MEBIBYTE = 1L << 20;

    private FileSize() {}

    // in mebibytes, without the unit
    public static String text(long bytes) {
        return String.format(Locale.ROOT, "%.1f", (double) bytes / MEBIBYTE);
    }
}
