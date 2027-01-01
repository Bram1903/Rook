/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client;

import ac.rook.protocol.network.client.ChatVisibility;
import ac.rook.protocol.packet.common.serverbound.ClientInformation;
import org.jspecify.annotations.Nullable;

// Options.buildPlayerInformation, sent while configuring and on each change
public final class ClientSettings {

    private @Nullable ChatVisibility chatVisibility;

    public void update(ClientInformation packet) {
        update(packet.chatVisibility());
    }

    public void update(ChatVisibility chatVisibility) {
        this.chatVisibility = chatVisibility;
    }

    public boolean chatIs(ChatVisibility visibility) {
        return visibility.equals(chatVisibility);
    }
}
