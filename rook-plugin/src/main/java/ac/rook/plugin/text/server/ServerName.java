/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.text.server;

import ac.rook.core.RookLogger;
import ac.rook.core.config.ConfigHolder;
import ac.rook.plugin.config.Environment;

import java.util.function.Supplier;

public final class ServerName implements Supplier<String> {

    private final ConfigHolder config;
    private final ServerPlaceholders placeholders;
    private volatile Filled filled;

    public ServerName(ConfigHolder config, ServerPlaceholders placeholders) {
        String written = config.current().alerts().server();

        this.config = config;
        this.placeholders = placeholders;
        this.filled = new Filled(written, written);
    }

    // filled once for each config, since it runs code of other plugins and alerts read it on every thread
    @Override
    public String get() {
        String written = config.current().alerts().server();
        Filled current = filled;
        return current.written() == written ? current.name() : fill(written);
    }

    public void refresh() {
        fill(config.current().alerts().server());
    }

    private String fill(String written) {
        // the previous name until then, for a placeholder that needs the name itself
        filled = new Filled(written, filled.name());
        String name = Environment.OF_PROCESS.fill(placeholders.fill(written), ServerName::missing);
        filled = new Filled(written, name);
        return name;
    }

    private static void missing(String variable) {
        RookLogger.LOG.warn("Missing environment variable {} for server-name", variable);
    }

    private record Filled(String written, String name) {}
}
