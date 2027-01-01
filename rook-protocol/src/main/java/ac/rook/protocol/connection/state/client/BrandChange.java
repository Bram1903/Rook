/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state.client;

import ac.rook.protocol.connection.state.ConnectionState;
import ac.rook.protocol.connection.state.StateChange;
import ac.rook.protocol.network.payload.BrandPayload;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.common.serverbound.ServerboundCustomPayload;
import org.jspecify.annotations.Nullable;

public final class BrandChange implements StateChange {

    @Override
    public void apply(Packet packet, ConnectionState state) {
        if (!(packet instanceof ServerboundCustomPayload payload)
                || !packet.values().check()) {
            return;
        }
        BrandPayload brand = brand(payload);
        if (brand != null) {
            state.clientBrand(brand.brand());
        }
    }

    // a brand vanilla could not read is no brand, and the packet goes on to the server
    private static @Nullable BrandPayload brand(ServerboundCustomPayload payload) {
        try {
            return payload.payload(PayloadType.BRAND);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
