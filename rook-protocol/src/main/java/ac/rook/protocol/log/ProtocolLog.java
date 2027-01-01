/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.log;

import java.util.logging.Logger;

public record ProtocolLog(
        Logger logger,
        LimitedLogger loggedIn,
        LimitedLogger tasks,
        LimitedLogger encoding,
        LimitedLogger unreadable,
        LimitedLogger definitions) {
    private static final int MAX_LINES = 20;

    public static ProtocolLog of(Logger logger) {
        return new ProtocolLog(
                logger,
                new LimitedLogger(logger, Integer.MAX_VALUE),
                new LimitedLogger(logger, MAX_LINES),
                new LimitedLogger(logger, MAX_LINES),
                new LimitedLogger(logger, MAX_LINES),
                new LimitedLogger(logger, MAX_LINES));
    }
}
