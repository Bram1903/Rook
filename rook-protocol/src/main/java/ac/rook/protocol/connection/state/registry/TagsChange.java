/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state.registry;

import ac.rook.protocol.connection.state.ConnectionState;
import ac.rook.protocol.connection.state.StateChange;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.common.clientbound.UpdateTags;
import ac.rook.protocol.registry.packed.PackedTags;
import ac.rook.protocol.user.pipeline.Position;

import java.util.List;

// vanilla's client takes the tags of a configuration at its end, and those sent in play at once
public final class TagsChange implements StateChange {
    private static final DecodedPackets<List<PackedTags>> DECODED = new DecodedPackets<>();

    private final Position position;
    private final boolean atOnce;

    public TagsChange(Position position, boolean atOnce) {
        this.position = position;
        this.atOnce = atOnce;
    }

    @Override
    public void apply(Packet packet, ConnectionState state) {
        if (!(packet instanceof UpdateTags tags)) {
            return;
        }
        List<PackedTags> decoded =
                DECODED.of(packet.values(), () -> packet.values().check() ? List.copyOf(tags.tags()) : null);
        if (decoded != null) {
            state.syncTags(position, decoded);
            if (atOnce) {
                state.finishConfiguration(position);
            }
        }
    }
}
