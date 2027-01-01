/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.configuration.serverbound;

import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.network.pack.KnownPack;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

import java.util.List;

public final class ServerboundSelectKnownPacks extends ServerboundPacket {
    private static final ObjectField<List<KnownPack>> KNOWN_PACKS = new ObjectField<>(0);
    private static final int MAX_PACKS = 64;

    public ServerboundSelectKnownPacks(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, KNOWN_PACKS.as(new ListCodec<>(KnownPack.CODEC, MAX_PACKS)));
    }

    public List<KnownPack> knownPacks() {
        return values.objectAt(KNOWN_PACKS);
    }

    public void knownPacks(List<KnownPack> knownPacks) {
        values.set(KNOWN_PACKS, knownPacks);
    }
}
