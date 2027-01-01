/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.marlow;

import ac.rook.protocol.network.payload.codec.PayloadCodec;
import ac.rook.protocol.network.payload.codec.PayloadReader;
import ac.rook.protocol.network.payload.codec.PayloadWriter;

// VersionPacket. Later releases only add fields behind these
record MarlowVersion(int major, int minor, int patch, boolean snapshot) {

    static final PayloadCodec<MarlowVersion> CODEC = new PayloadCodec<>() {
        @Override
        public MarlowVersion decode(PayloadReader in) {
            return new MarlowVersion(in.readVarInt(), in.readVarInt(), in.readVarInt(), in.readBoolean());
        }

        @Override
        public void encode(PayloadWriter out, MarlowVersion version) {
            out.writeVarInt(version.major());
            out.writeVarInt(version.minor());
            out.writeVarInt(version.patch());
            out.writeBoolean(version.snapshot());
        }
    };

    // the releases before 2.0.0 and its snapshots remove a crystal at once, which no server can follow
    boolean outdated() {
        return major < 2 || major == 2 && minor == 0 && patch == 0 && snapshot;
    }
}
