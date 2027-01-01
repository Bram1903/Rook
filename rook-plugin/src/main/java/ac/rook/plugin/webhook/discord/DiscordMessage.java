/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.discord;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// one container of Discord's components, https://docs.discord.com/developers/components/reference
public final class DiscordMessage {

    private static final int MAX_TITLE = 256;
    private static final int MAX_FOOTER = 1024;
    private static final int MAX_TEXT = 4000;

    private final String title;
    private final Map<String, Object> message = new LinkedHashMap<>();
    private List<String> lines = List.of();
    private String footer = "";
    private String picture = "";
    private String pings = "";
    private String withoutFile = "";
    private int colour;
    private Optional<Path> file = Optional.empty();

    private DiscordMessage(String title) {
        this.title = DiscordText.cut(title, MAX_TITLE);

        message.put("flags", DiscordComponents.COMPONENTS_V2);
        ping(List.of());
    }

    public static DiscordMessage titled(String title) {
        return new DiscordMessage(title);
    }

    public DiscordMessage sender(String username, String avatar) {
        put("username", username);
        put("avatar_url", avatar);
        return this;
    }

    public DiscordMessage colour(int rgb) {
        this.colour = rgb;
        return this;
    }

    public DiscordMessage picture(String url) {
        this.picture = url;
        return this;
    }

    public DiscordMessage lines(List<String> lines) {
        this.lines = List.copyOf(lines);
        return this;
    }

    public DiscordMessage footer(String footer) {
        this.footer = DiscordText.cut(footer, MAX_FOOTER);
        return this;
    }

    public DiscordMessage ping(List<String> roles) {
        this.pings =
                String.join(" ", roles.stream().map(role -> "<@&" + role + ">").toList());
        message.put("allowed_mentions", Map.of("parse", List.of(), "roles", roles));
        return this;
    }

    // withoutFile takes the place of a file that Discord does not accept
    public DiscordMessage file(Path file, String withoutFile) {
        this.file = Optional.of(file);
        this.withoutFile = DiscordText.cut(withoutFile, MAX_FOOTER);
        return this;
    }

    public DiscordPost post() {
        String without = json(DiscordComponents.text(withoutFile));
        return file.map(sent -> new DiscordPost(
                        json(DiscordComponents.file(sent.getFileName().toString())), file, without))
                .orElseGet(() -> new DiscordPost(without, Optional.empty(), without));
    }

    private String json(Optional<Map<String, Object>> last) {
        List<Map<String, Object>> parts = new ArrayList<>();
        String below = "-# " + (footer.isEmpty() ? "" : footer + " · ") + "<t:"
                + Instant.now().getEpochSecond() + ":f>";
        String above = title.isEmpty() ? "" : "### " + title + "\n";
        int left = MAX_TEXT - above.length() - below.length() - pings.length() - withoutFile.length();
        String text = above + DiscordText.cut(String.join("\n", lines), left);
        parts.add(DiscordComponents.section(text, picture));
        last.ifPresent(parts::add);
        parts.add(DiscordComponents.SEPARATOR);
        DiscordComponents.text(below).ifPresent(parts::add);

        List<Map<String, Object>> components = new ArrayList<>();
        DiscordComponents.text(pings).ifPresent(components::add);
        components.add(DiscordComponents.container(colour, parts));
        Map<String, Object> whole = new LinkedHashMap<>(message);
        whole.put("components", components);
        return DiscordJson.of(whole);
    }

    private void put(String key, String text) {
        if (!text.isEmpty()) {
            message.put(key, text);
        }
    }
}
