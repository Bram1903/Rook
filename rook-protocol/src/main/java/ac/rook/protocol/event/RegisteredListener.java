/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event;

import ac.rook.protocol.log.LimitedLogger;

public record RegisteredListener<L>(ListenerTarget target, int priority, L listener, LimitedLogger failures) {}
