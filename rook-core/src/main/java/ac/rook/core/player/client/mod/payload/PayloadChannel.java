/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.payload;

import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.packet.common.serverbound.ServerboundCustomPayload;

import java.util.function.Consumer;

public record PayloadChannel<P>(PayloadType<P> type, Consumer<P> reader) {

    public boolean onPacket(ServerboundCustomPayload packet) {
        P payload;
        try {
            payload = packet.payload(type);
        } catch (IllegalArgumentException _) {
            return false;
        }
        if (payload == null) {
            return false;
        }
        reader.accept(payload);
        return true;
    }
}
