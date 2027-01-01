/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.transport;

import io.netty.channel.Channel;

// read in Geyser: its players join through a local channel, accepted by a server channel of this class
final class GeyserChannel {
    private static final String SERVER_CHANNEL = "org.geysermc.geyser.network.java.LocalServerChannelWrapper";

    boolean accepted(Channel channel) {
        Channel parent = channel.parent();
        return parent != null && parent.getClass().getName().equals(SERVER_CHANNEL);
    }
}
