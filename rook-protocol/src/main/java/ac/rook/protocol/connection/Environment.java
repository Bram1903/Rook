/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection;

import ac.rook.protocol.log.ProtocolLog;
import ac.rook.protocol.time.TimeSource;
import ac.rook.protocol.user.bedrock.BedrockLookup;

public record Environment(TimeSource time, ProtocolLog log, BedrockLookup bedrock) {}
