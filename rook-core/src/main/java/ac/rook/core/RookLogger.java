/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core;

import net.kyori.adventure.text.logger.slf4j.ComponentLogger;

public final class RookLogger {

    // named for the plugin, so the server prints every line under Rook's prefix whichever class wrote it
    public static final ComponentLogger LOG = ComponentLogger.logger("Rook");

    private RookLogger() {}
}
