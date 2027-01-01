/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.attribute.codec;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes.AttributeSnapshot;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.attribute.AttributeModifier;
import ac.rook.protocol.world.entity.attribute.AttributeModifier.Operation;

import java.util.List;

public final class AttributesCodecByProtocol implements CodecByProtocol<List<AttributeSnapshot>> {
    private static final int MAX_ATTRIBUTES = 128;
    private static final List<Operation> OPERATIONS =
            List.of(Operation.ADD_VALUE, Operation.ADD_MULTIPLIED_BASE, Operation.ADD_MULTIPLIED_TOTAL);

    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();
    private final RegistryEntryCodecByProtocol<Attribute> entry =
            new RegistryEntryCodecByProtocol<>(Registries.ATTRIBUTE);

    @Override
    public Codec<List<AttributeSnapshot>> on(ProtocolIds protocol) {
        Protocol number = protocol.protocol();
        Codec<Operation> operation = new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, OPERATIONS);
        Codec<AttributeModifier> modifier = new AttributeModifierCodec<>(
                identifier.on(protocol), AttributeModifier::id, AttributeModifier::new, operation);
        AttributeSnapshotCodec snapshot = new AttributeSnapshotCodec(entry.on(protocol), modifier);
        return new AttributesCodec(snapshot, number.isBefore(Release.V26_2) ? Integer.MAX_VALUE : MAX_ATTRIBUTES);
    }
}
