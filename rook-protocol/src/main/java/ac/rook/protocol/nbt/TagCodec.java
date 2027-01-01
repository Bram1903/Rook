/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.nbt.read.TagCheck;
import ac.rook.protocol.nbt.read.TagReader;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.nbt.write.TagWriter;
import org.jspecify.annotations.Nullable;

public final class TagCodec<T extends Tag> implements Codec<@Nullable T> {
    private final Class<T> root;
    private final NbtFormat format;
    private final NbtLimits limits;
    private final TagCheck check;
    private final TagWriter writer;

    public TagCodec(Class<T> root, NbtFormat format, NbtLimits limits) {
        this.root = root;
        this.format = format;
        this.limits = limits;
        this.check = new TagCheck(format.listBytes());
        this.writer = new TagWriter(format.wrapsLists(), limits);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return check.root(buffer, index, end, limits, compoundOnly());
    }

    @Override
    public @Nullable T decode(Buffer buffer, int index) {
        return root.cast(new TagReader(buffer, index, format.wrapsLists()).root());
    }

    @Override
    public int encode(Buffer buffer, int index, @Nullable T value) {
        return writer.root(buffer, index, value, compoundOnly());
    }

    private boolean compoundOnly() {
        return root == CompoundTag.class;
    }
}
