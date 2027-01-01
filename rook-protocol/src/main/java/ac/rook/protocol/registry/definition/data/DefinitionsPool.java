/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.definition.data;

import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.data.file.FileFormat;

public final class DefinitionsPool {

    public PooledDefinitions read(byte[] bytes) {
        ByteReader reader = new ByteReader(bytes, "definitions.pool");
        FileFormat.DEFINITIONS_POOL.readFrom(reader);
        byte[][] tags = new byte[reader.readCount()][];
        for (int definition = 0; definition < tags.length; definition++) {
            tags[definition] = reader.readBytes();
        }
        reader.requireEnd();
        return new PooledDefinitions(tags);
    }
}
