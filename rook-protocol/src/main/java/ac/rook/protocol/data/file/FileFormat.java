/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.file;

public enum FileFormat {
    NAMES_POOL((byte) 1),
    TABLES_POOL((byte) 2),
    BLOCKS_POOL((byte) 22),
    TAGS_POOL((byte) 11),
    COMPONENTS_POOL((byte) 13),
    ATTRIBUTES_POOL((byte) 14),
    MENUS_POOL((byte) 16),
    ENTITY_DATA_POOL((byte) 16),
    DEFINITIONS_POOL((byte) 17),
    ENTITY_DIMENSIONS_POOL((byte) 21),
    PROTOCOL((byte) 14);

    private final byte code;

    FileFormat(byte code) {
        this.code = code;
    }

    public byte code() {
        return code;
    }

    public void readFrom(ByteReader reader) {
        byte read = reader.readByte();
        if (read != code) {
            throw new IllegalArgumentException(
                    "Expected format " + code + " for a " + this + " in " + reader.file() + " but got " + read);
        }
    }
}
