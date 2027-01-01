/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.disable;

import ac.rook.core.player.client.mod.payload.ModPayloads;
import ac.rook.core.player.client.mod.payload.ModProtocol;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.registry.Identifier;

public final class FastCrystal implements ModProtocol {

    private static final PayloadType<byte[]> DISABLE =
            PayloadType.bytes(Identifier.parse("fastcrystal:disable_fast_crystal"));

    private boolean sent;

    @Override
    public void update(ModPayloads payloads) {
        if (!sent && payloads.registered(DISABLE)) {
            sent = true;
            payloads.send(DISABLE, EMPTY);
        }
    }
}
