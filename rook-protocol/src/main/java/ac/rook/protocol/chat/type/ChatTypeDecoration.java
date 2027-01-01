/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat.type;

import ac.rook.protocol.nbt.tag.CompoundTag;

import java.util.List;
import java.util.Locale;

public record ChatTypeDecoration(String translationKey, List<Parameter> parameters, CompoundTag style) {
    public ChatTypeDecoration {
        parameters = List.copyOf(parameters);
    }

    public enum Parameter {
        SENDER,
        TARGET,
        CONTENT;

        @Override
        public String toString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
