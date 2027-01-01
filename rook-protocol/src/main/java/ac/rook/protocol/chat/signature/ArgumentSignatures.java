/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat.signature;

import java.util.List;
import java.util.Objects;

public record ArgumentSignatures(List<Entry> entries) {
    public ArgumentSignatures {
        entries = List.copyOf(entries);
    }

    @Override
    public String toString() {
        return "ArgumentSignatures" + entries;
    }

    public record Entry(String name, MessageSignature signature) {
        public Entry {
            Objects.requireNonNull(name);
            Objects.requireNonNull(signature);
        }
    }
}
