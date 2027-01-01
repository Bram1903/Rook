/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.sound;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.registry.Registries;

public final class SoundEventCodecByProtocol implements CodecByProtocol<SoundEvent> {
    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();

    @Override
    public Codec<SoundEvent> on(ProtocolIds protocol) {
        return new SoundEventHolderCodec(
                protocol.registries().registry(Registries.SOUND_EVENT), new SoundEventCodec(identifier.on(protocol)));
    }
}
