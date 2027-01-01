/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.discord;

import java.util.List;
import java.util.Map;
import java.util.Optional;

// https://docs.discord.com/developers/components/reference#component-object-component-types
final class DiscordComponents {

    static final int COMPONENTS_V2 = 1 << 15;
    static final Map<String, Object> SEPARATOR = Map.of("type", 14);

    private static final int SECTION = 9;
    private static final int TEXT = 10;
    private static final int THUMBNAIL = 11;
    private static final int FILE = 13;
    private static final int CONTAINER = 17;

    private DiscordComponents() {}

    static Optional<Map<String, Object>> text(String content) {
        return content.isBlank() ? Optional.empty() : Optional.of(Map.of("type", TEXT, "content", content));
    }

    // Discord has no section without a picture
    static Map<String, Object> section(String content, String picture) {
        Map<String, Object> text = Map.of("type", TEXT, "content", content);
        if (picture.isEmpty()) {
            return text;
        }
        Map<String, Object> thumbnail = Map.of("type", THUMBNAIL, "media", Map.of("url", picture));
        return Map.of("type", SECTION, "components", List.of(text), "accessory", thumbnail);
    }

    static Optional<Map<String, Object>> file(String name) {
        return Optional.of(Map.of("type", FILE, "file", Map.of("url", "attachment://" + name)));
    }

    static Map<String, Object> container(int colour, List<Map<String, Object>> parts) {
        return Map.of("type", CONTAINER, "accent_color", colour, "components", parts);
    }
}
