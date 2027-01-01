/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.schema;

import org.jspecify.annotations.Nullable;

import java.util.Arrays;

// the schemas by the description and packet id of a row. Arrays, as every recorded row is looked up
final class SchemaIndex {
    private static final @Nullable WrittenSchema[] NONE = new WrittenSchema[0];

    private @Nullable WrittenSchema[][] byDescription = new WrittenSchema[0][];

    @Nullable
    WrittenSchema find(int description, int id) {
        if (description >= byDescription.length) {
            return null;
        }
        @Nullable WrittenSchema[] byId = byDescription[description];
        int index = id - Schema.Packet.NO_ID;
        return index < byId.length ? byId[index] : null;
    }

    void put(int description, int id, WrittenSchema schema) {
        int descriptions = byDescription.length;
        if (description >= descriptions) {
            byDescription = Arrays.copyOf(byDescription, description + 1);
            Arrays.fill(byDescription, descriptions, description + 1, NONE);
        }
        int index = id - Schema.Packet.NO_ID;
        if (index >= byDescription[description].length) {
            byDescription[description] = Arrays.copyOf(byDescription[description], index + 1);
        }
        byDescription[description][index] = schema;
    }
}
