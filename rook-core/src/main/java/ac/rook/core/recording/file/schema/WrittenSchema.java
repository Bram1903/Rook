/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.schema;

import ac.rook.core.recording.file.batch.BatchMark;

public record WrittenSchema(int number, boolean packet, boolean clientbound, int idBytes, int marks) {

    static WrittenSchema of(int number, Schema schema, int idBytes) {
        boolean clientbound = schema instanceof Schema.Packet packet && packet.clientbound();
        return new WrittenSchema(number, schema instanceof Schema.Packet, clientbound, idBytes, BatchMark.of(schema));
    }
}
