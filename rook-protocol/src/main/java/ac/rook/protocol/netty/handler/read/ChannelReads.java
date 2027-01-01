/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.handler.read;

import ac.rook.protocol.netty.HandlerLogger;
import ac.rook.protocol.netty.transport.ChannelTransport;

public record ChannelReads(
        ChannelTransport transport, ReadTimestamp timestamp, ChannelState state, HandlerLogger logger) {}
