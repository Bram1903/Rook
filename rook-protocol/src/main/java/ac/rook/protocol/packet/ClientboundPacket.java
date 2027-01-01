/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet;

import ac.rook.protocol.codec.field.values.FieldValues;

public abstract non-sealed class ClientboundPacket extends Packet {
    protected ClientboundPacket(FieldValues values) {
        super(values);
    }
}
