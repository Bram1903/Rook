/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.read;

import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.state.UserState;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;

import java.util.concurrent.TimeUnit;

// how many bytes of items a client sends. Every other packet it sends is short, or is not decoded
public final class ItemLimit {
    // twice what vanilla lets the data of one item hold (NbtAccounter.DEFAULT_NBT_QUOTA)
    private static final long MAX_BYTES = 4 << 20;
    // from 1.21.5 on the server skips a creative item outside creative mode unread
    // (GameProtocols.HAS_INFINITE_MATERIALS)
    private static final long MAX_SKIPPED_BYTES = 64 << 10;
    private static final long NANOS_PER_BYTE = TimeUnit.SECONDS.toNanos(1) >> 20;

    private final UserState user;
    private long bytes;
    private long countedAt;

    public ItemLimit(UserState user) {
        this.user = user;
    }

    boolean exceeded(CurrentPacket packet) {
        PacketType<?> type = packet.type();
        if (!Play.Serverbound.CONTAINER_CLICK.equals(type) && !Play.Serverbound.SET_CREATIVE_MODE_SLOT.equals(type)) {
            return false;
        }
        long nanos = packet.nanos();
        long expired = Math.max(0, nanos - countedAt) / NANOS_PER_BYTE;
        bytes = Math.max(0, bytes - expired) + packet.end() - packet.start();
        countedAt = nanos;
        boolean skipped = Play.Serverbound.SET_CREATIVE_MODE_SLOT.equals(type) && !user.hadInfiniteMaterials();
        return bytes > (skipped ? MAX_SKIPPED_BYTES : MAX_BYTES);
    }
}
