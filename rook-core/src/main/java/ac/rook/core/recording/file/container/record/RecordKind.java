/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.container.record;

// a reader passes over a number it does not know, so a later build can add one
public final class RecordKind {

    public static final int HEADER = 1;
    public static final int SCHEMAS = 2;
    public static final int BATCH = 3;
    public static final int SUMMARY = 4;
    public static final int INDEX = 5;
    public static final int END = 6;

    private RecordKind() {}
}
