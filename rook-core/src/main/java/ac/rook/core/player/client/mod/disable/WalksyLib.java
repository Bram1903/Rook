/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.disable;

import ac.rook.core.player.client.mod.payload.ModPayloads;
import ac.rook.core.player.client.mod.payload.ModProtocol;
import ac.rook.protocol.network.payload.codec.PayloadCodec;
import ac.rook.protocol.network.payload.codec.PayloadReader;
import ac.rook.protocol.network.payload.codec.PayloadWriter;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.registry.Identifier;

import java.nio.charset.StandardCharsets;
import java.util.List;

// the library that switches off Consumable Optimizer from 2.2.4 on, and Anchor Optimizer, which removes an anchor and
// the glowstone beside it ahead of the server. It forgets what a server switched off at the login packet
public final class WalksyLib implements ModProtocol {

    private static final PayloadType<List<String>> CONTROL =
            PayloadType.of(Identifier.parse("walksylib:control"), new SwitchedOff());
    private static final List<String> MODS = List.of(ConsumableOptimizer.MOD_ID, "anchoroptimizer");

    private boolean sent;

    @Override
    public void login() {
        sent = false;
    }

    @Override
    public void update(ModPayloads payloads) {
        if (!sent && payloads.registered(CONTROL)) {
            sent = true;
            payloads.send(CONTROL, MODS);
        }
    }

    // ServerControlPayload of WalksyLib 2: each mod with its size ahead of it, off as a whole and with no feature
    private static final class SwitchedOff implements PayloadCodec<List<String>> {

        private static final int PROTOCOL = 4;
        private static final int LENGTHS_AND_FLAG = 4;

        @Override
        public List<String> decode(PayloadReader in) {
            throw new IllegalArgumentException("The client sends none");
        }

        @Override
        public void encode(PayloadWriter out, List<String> mods) {
            out.writeVarInt(PROTOCOL);
            out.writeVarInt(mods.size());
            for (String mod : mods) {
                out.writeVarInt(mod.getBytes(StandardCharsets.UTF_8).length + LENGTHS_AND_FLAG);
                out.writeString(mod);
                out.writeBoolean(true);
                out.writeString("");
                out.writeVarInt(0);
            }
            out.writeVarInt(0);
        }
    }
}
