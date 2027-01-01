/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.definition;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.string.IdentifierCheck;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.DoubleTag;
import ac.rook.protocol.nbt.tag.FloatTag;
import ac.rook.protocol.nbt.tag.ListTag;
import ac.rook.protocol.nbt.tag.LongTag;
import ac.rook.protocol.nbt.tag.NumericTag;
import ac.rook.protocol.nbt.tag.StringTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

public final class DefinitionParts {
    private final Protocol protocol;

    public DefinitionParts(Protocol protocol) {
        this.protocol = protocol;
    }

    // through 26.1 a flag is the number cut to a byte, and from 26.2 any number that is not 0
    public @Nullable Boolean flag(CompoundTag compound, String key) {
        boolean anyNumber = protocol.isAtLeast(Release.V26_2);
        return switch (compound.get(key)) {
            case NumericTag number when anyNumber -> number.doubleValue() != 0.0;
            case FloatTag(float value) -> (byte) (int) value != 0;
            case DoubleTag(double value) -> (byte) (int) value != 0;
            case NumericTag number -> (byte) number.longValue() != 0;
            case null, default -> null;
        };
    }

    public @Nullable Integer integer(CompoundTag compound, String key) {
        return compound.get(key) instanceof NumericTag number ? (int) number.longValue() : null;
    }

    public @Nullable Float floatNumber(CompoundTag compound, String key) {
        return compound.get(key) instanceof NumericTag number ? floatNumber(number) : null;
    }

    public float floatNumber(NumericTag number) {
        return number instanceof LongTag(long value) ? (float) value : (float) number.doubleValue();
    }

    public @Nullable Identifier identifier(@Nullable Tag tag) {
        return tag instanceof StringTag(String written) ? identifier(written) : null;
    }

    public @Nullable Identifier identifier(String written) {
        Identifier identifier = Identifier.parse(written);
        return IdentifierCheck.V1_21_4.allows(identifier) ? identifier : null;
    }

    public @Nullable Identifier identifier(CompoundTag compound, String key) {
        return identifier(compound.get(key));
    }

    // vanilla reads a text from a string, a compound or a list that is not empty
    public @Nullable Text text(CompoundTag compound, String key) {
        return switch (compound.get(key)) {
            case StringTag string -> new Text(string);
            case CompoundTag text -> new Text(text);
            case ListTag list when !list.tags().isEmpty() -> new Text(list);
            case null, default -> null;
        };
    }
}
