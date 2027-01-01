/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.configuration.clientbound;

import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.registry.packed.PackedRegistry;
import ac.rook.protocol.registry.packed.PackedRegistryCodecByProtocol;
import ac.rook.protocol.release.Release;

public final class RegistryData extends ClientboundPacket {
    private static final ObjectField<PackedRegistry> REGISTRY = new ObjectField<>(0);

    public RegistryData(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, REGISTRY.as(new PackedRegistryCodecByProtocol()));
    }

    public PackedRegistry registry() {
        return values.objectAt(REGISTRY);
    }

    public void registry(PackedRegistry registry) {
        values.set(REGISTRY, registry);
    }
}
