/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.log;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class LimitedLogger {
    private final Logger logger;
    private final int maxLines;
    private final AtomicInteger lines = new AtomicInteger();
    private final ControlCharacters characters = new ControlCharacters();

    public LimitedLogger(Logger logger, int maxLines) {
        this.logger = logger;
        this.maxLines = maxLines;
    }

    public void log(Level level, Supplier<String> message) {
        if (allowed(level)) {
            logger.log(level, characters.escape(message.get()));
        }
    }

    public void log(Level level, Throwable thrown, Supplier<String> message) {
        if (allowed(level)) {
            logger.log(level, characters.escape(message.get()), EscapedThrowable.of(thrown, characters));
        }
    }

    private boolean allowed(Level level) {
        return logger.isLoggable(level) && lines.get() < maxLines && lines.incrementAndGet() <= maxLines;
    }
}
