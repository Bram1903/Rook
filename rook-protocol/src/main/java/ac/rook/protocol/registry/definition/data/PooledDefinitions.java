/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.definition.data;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.nbt.NbtFormat;
import ac.rook.protocol.nbt.NbtLimits;
import ac.rook.protocol.nbt.TagCodec;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.release.Protocol;

public final class PooledDefinitions {
    private final byte[][] tags;

    PooledDefinitions(byte[][] tags) {
        this.tags = tags;
    }

    public int size() {
        return tags.length;
    }

    public Tag tag(int definition, Protocol protocol) {
        TagCodec<Tag> codec = new TagCodec<>(Tag.class, NbtFormat.of(protocol), NbtLimits.TRUSTED);
        Tag tag = codec.decode(Buffer.wrap(tags[definition]), 0);
        if (tag == null) {
            throw new IllegalStateException("Expected a tag as the pooled definition " + definition);
        }
        return tag;
    }
}
