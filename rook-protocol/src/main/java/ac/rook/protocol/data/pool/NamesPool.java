/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.pool;

import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.data.file.FileFormat;

public final class NamesPool {

    public String[] read(byte[] bytes) {
        ByteReader reader = new ByteReader(bytes, "names.pool");
        FileFormat.NAMES_POOL.readFrom(reader);
        String[] names = new String[reader.readCount()];
        for (int number = 0; number < names.length; number++) {
            names[number] = reader.readText();
            if (names[number].isEmpty()) {
                throw reader.malformed("holds an empty name");
            }
        }
        reader.requireEnd();
        return names;
    }
}
