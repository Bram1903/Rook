/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.release;

public record ProtocolInUse(int index, ProtocolCodecs codecs) {
    public ProtocolInUse ofConnection() {
        return new ProtocolInUse(
                index,
                new ProtocolCodecs(
                        codecs.ids(), codecs.packets(), codecs.table().copy()));
    }
}
