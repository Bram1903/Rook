/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.channel;

import ac.rook.protocol.netty.HandlerLogger;
import ac.rook.protocol.netty.pipeline.HandlerPositions;
import ac.rook.protocol.netty.pipeline.snapshot.PipelineWatch;
import ac.rook.protocol.netty.transport.EntryContexts;

record ChannelHandlers(HandlerPositions positions, EntryContexts entries, PipelineWatch watch, HandlerLogger logger) {}
