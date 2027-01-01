/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message;

import ac.rook.core.config.section.ConfigSection;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record Message(String text, Set<String> placeholders) {

    public static final String CALLSIGN = "callsign";

    private static final Pattern PLACEHOLDER = Pattern.compile("<rk_([^<>:\\s]+)|%rk_([^%\\s]+)%");

    public static Message of(String text, String... extra) {
        return of(text, List.of(extra));
    }

    public static Message of(String text, Collection<String> extra) {
        Set<String> placeholders = new HashSet<>(extra);
        placeholders.add(CALLSIGN);
        Matcher used = PLACEHOLDER.matcher(text);
        while (used.find()) {
            placeholders.add(used.group(1));
        }
        return new Message(text, Set.copyOf(placeholders));
    }

    public static List<Message> readAll(ConfigSection section, String key, List<Message> defaults) {
        List<String> placeholders = defaults.stream()
                .flatMap(line -> line.placeholders().stream())
                .distinct()
                .toList();
        List<String> texts = defaults.stream().map(Message::text).toList();
        List<Message> lines = new ArrayList<>();
        for (String text : section.list(key, "lines", texts)) {
            Message line = new Message(text, Set.copyOf(placeholders));
            String unknown = line.unknownPlaceholders(text);
            if (!unknown.isEmpty()) {
                section.report(key, unknown);
            }
            lines.add(line);
        }
        return List.copyOf(lines);
    }

    public Set<String> used() {
        Set<String> names = new HashSet<>();
        Matcher used = PLACEHOLDER.matcher(text);
        while (used.find()) {
            if (used.group(1) != null && !used.group(1).equals(CALLSIGN)) {
                names.add(used.group(1));
            }
        }
        return names;
    }

    public Message read(ConfigSection section, String key) {
        String read = section.text(key, text);
        String unknown = unknownPlaceholders(read);
        if (!unknown.isEmpty()) {
            section.report(key, unknown);
        }
        return new Message(read, placeholders);
    }

    private String unknownPlaceholders(String read) {
        StringJoiner unknown = new StringJoiner(", ");
        Matcher used = PLACEHOLDER.matcher(read);
        while (used.find()) {
            String name = used.group(1);
            String legacy = used.group(2);
            if (legacy != null && placeholders.contains(legacy)) {
                unknown.add("%rk_" + legacy + "% is now <rk_" + legacy + ">");
            } else if (legacy != null) {
                unknown.add("no placeholder %rk_" + legacy + "%");
            } else if (!placeholders.contains(name.toLowerCase(Locale.ROOT))) {
                unknown.add("no placeholder <rk_" + name + ">");
            }
        }
        return unknown.toString();
    }
}
