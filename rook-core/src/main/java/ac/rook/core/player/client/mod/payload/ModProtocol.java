/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.payload;

import java.util.List;

public interface ModProtocol {

    byte[] EMPTY = new byte[0];

    default List<PayloadChannel<?>> channels() {
        return List.of();
    }

    default void login() {}

    default void restart() {}

    // sent by the server or another plugin
    default void serverPayload(String channel, byte[] data) {}

    void update(ModPayloads payloads);
}
