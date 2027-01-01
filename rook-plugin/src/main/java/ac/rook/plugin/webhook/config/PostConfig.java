/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.config;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.section.ConfigSection;
import ac.rook.plugin.text.Palette;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

// webhook is a name under webhooks, and empty where the post is off
public record PostConfig(
        String webhook, int colour, List<String> ping, Message title, List<Message> lines, Message footer) {

    private static final Pattern COLOUR = Pattern.compile("#[0-9a-fA-F]{6}");
    private static final Pattern ROLE = Pattern.compile("\\d{1,20}");
    private static final int MAX_ROLES = 50;
    private static final List<String> SHARED = List.of("player", "uuid", "client", "server");

    static final PostConfig PUNISHMENTS = of(
            "<rk_callsign> Punishment",
            Palette.OFF.colour().value(),
            List.of("type", "check", "category", "level", "details", "command"),
            "**Player** <rk_player>",
            "**Check** <rk_check> VL[<rk_level>]",
            "**Details** <rk_details>",
            "**Command** <rk_command>");
    static final PostConfig RECORDINGS = of(
            "<rk_callsign> Recording",
            Palette.MARK.colour().value(),
            List.of("reason", "length", "start", "checks", "punishments", "file", "size"),
            "**Player** <rk_player>",
            "**Client** <rk_client>",
            "**Saved** <rk_reason>",
            "**Length** <rk_length> from <rk_start>",
            "**Flags** <rk_checks>",
            "**Punishments** <rk_punishments>",
            "**File** <rk_file>, <rk_size>");

    static PostConfig of(String title, int colour, List<String> placeholders, String... lines) {
        List<String> all = Stream.concat(SHARED.stream(), placeholders.stream()).toList();
        return new PostConfig(
                "",
                colour,
                List.of(),
                Message.of(title, all),
                Stream.of(lines).map(line -> Message.of(line, all)).toList(),
                Message.of("<rk_server>", all));
    }

    static PostConfig read(ConfigSection post, PostConfig defaults) {
        return new PostConfig(
                post.text("webhook", defaults.webhook()).strip(),
                colour(post, defaults.colour()),
                ping(post),
                defaults.title().read(post, "title"),
                Message.readAll(post, "lines", defaults.lines()),
                defaults.footer().read(post, "footer"));
    }

    private static int colour(ConfigSection post, int fallback) {
        String colour = post.text("colour", "#%06x".formatted(fallback));
        if (!COLOUR.matcher(colour).matches()) {
            post.report("colour", "expected a colour such as #e0a43e");
            return fallback;
        }
        return Integer.parseInt(colour.substring(1), 16);
    }

    private static List<String> ping(ConfigSection post) {
        List<String> roles = new ArrayList<>();
        for (String role : post.list("ping", "role ids", List.of())) {
            if (!ROLE.matcher(role).matches()) {
                post.report("ping", "expected a list of role ids");
            } else if (roles.size() == MAX_ROLES) {
                post.report("ping", "more than " + MAX_ROLES + " roles");
            } else {
                roles.add(role);
            }
        }
        return List.copyOf(roles);
    }
}
