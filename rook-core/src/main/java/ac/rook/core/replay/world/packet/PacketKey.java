/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.packet;

import ac.rook.protocol.packet.type.PacketType;

public record PacketKey(PacketType<?> type, Object subject) {

    private static final int KEY_BYTES = 128;

    public static PacketKey whole(PacketType<?> type) {
        return new PacketKey(type, "");
    }

    public static long memory(Object key) {
        return key instanceof String text ? KEY_BYTES + (long) Character.BYTES * text.length() : KEY_BYTES;
    }
}
