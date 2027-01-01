/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.transport;

import com.viaversion.viaversion.api.platform.ViaChannelHandler;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import io.netty.channel.ChannelHandler;

// read in ViaVersion 5.7.1: its handlers have the connection, which knows the protocol of the client
public final class ViaVersionClient {
    public static final String DECODER = "via-decoder";
    public static final String ENCODER = "via-encoder";
    public static final int UNKNOWN = -1;

    public int protocol(ChannelHandler decoder) {
        if (!(decoder instanceof ViaChannelHandler handler)) {
            return UNKNOWN;
        }
        ProtocolVersion version = handler.connection().getProtocolInfo().protocolVersion();
        return version == null || !version.isKnown() ? UNKNOWN : version.getVersion();
    }
}
