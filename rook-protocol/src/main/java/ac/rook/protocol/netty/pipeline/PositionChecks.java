/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.pipeline;

import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.netty.HandlerLogger;
import ac.rook.protocol.netty.pipeline.lookup.PositionLookup;

import java.util.function.Function;

public record PositionChecks(Function<Connection, PositionLookup> lookups, HandlerLogger logger, Runnable changed) {}
