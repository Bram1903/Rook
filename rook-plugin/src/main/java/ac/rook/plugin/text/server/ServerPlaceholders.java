/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.text.server;

import ac.rook.core.RookLogger;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// the placeholders of other plugins, such as %server_name%, in the texts of config.yml and webhooks.yml
public final class ServerPlaceholders {

    public static final Source NONE = (_, placeholder) -> placeholder;
    public static final String PATTERN = "%[^%\\s]+%";

    private static final Pattern PLACEHOLDER = Pattern.compile(PATTERN);
    private static final Pattern COLOUR = Pattern.compile("§.");

    private volatile Source source = NONE;

    public void source(Source source) {
        this.source = source;
    }

    public static boolean in(String text) {
        return PLACEHOLDER.matcher(text).find();
    }

    public String fill(String text) {
        return PLACEHOLDER
                .matcher(text)
                .replaceAll(used -> Matcher.quoteReplacement(value(Optional.empty(), used.group())));
    }

    // on any thread. Returns the placeholder itself where no plugin fills it
    public String value(Optional<UUID> player, String placeholder) {
        try {
            return COLOUR.matcher(source.value(player, placeholder)).replaceAll("");
        } catch (Exception | LinkageError failure) {
            RookLogger.LOG.warn("Failed to resolve placeholder {}", placeholder, failure);
            return placeholder;
        }
    }

    @FunctionalInterface
    public interface Source {

        String value(Optional<UUID> player, String placeholder);
    }
}
