/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.disable;

import ac.rook.core.player.client.mod.payload.ModPayloads;
import ac.rook.core.player.client.mod.payload.ModProtocol;
import ac.rook.core.player.client.mod.payload.PayloadChannel;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.registry.Identifier;

import java.util.List;

// 2.2.0 to 2.2.2, which turn themselves on again at every join and send a handshake for it. Each payload prints a line
// in the player's chat, so a handshake gets one
public final class ConsumableOptimizer implements ModProtocol {

    static final String MOD_ID = "consumableoptimizer";

    private static final PayloadType<byte[]> HANDSHAKE =
            PayloadType.bytes(Identifier.parse("consumable_optimizer:handshake_payload"));
    private static final PayloadType<byte[]> DISABLE =
            PayloadType.bytes(Identifier.parse("consumable_optimizer:disable_payload"));

    private boolean on;

    @Override
    public List<PayloadChannel<?>> channels() {
        return List.of(new PayloadChannel<>(HANDSHAKE, _ -> on = true));
    }

    @Override
    public void update(ModPayloads payloads) {
        if (on) {
            on = false;
            payloads.send(DISABLE, EMPTY);
        }
    }
}
