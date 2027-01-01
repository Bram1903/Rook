/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.discord;

import ac.rook.core.config.message.Message;
import ac.rook.plugin.text.server.ServerPlaceholders;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DiscordText {

    private static final Pattern PLACEHOLDER = Pattern.compile("<rk_([^<>:\\s]+)>");
    private static final Pattern FILLED = Pattern.compile("<rk_(?<rook>[^<>:\\s]+)>|" + ServerPlaceholders.PATTERN);
    private static final Pattern MARKDOWN = Pattern.compile("[\\\\*_~`|>#\\[\\]()<@:]");
    // with the marks that turn the reading direction of what follows
    private static final Pattern CONTROL = Pattern.compile("[\\p{Cntrl}\\u202A-\\u202E\\u2066-\\u2069]+");
    private static final int MAX_VALUE_LENGTH = 500;

    private final Map<String, String> plain = new HashMap<>();
    private final Map<String, String> markdown = new HashMap<>();

    private final UnaryOperator<String> serverPlaceholders;

    public DiscordText(UnaryOperator<String> serverPlaceholders) {
        this.serverPlaceholders = serverPlaceholders;

        put(Message.CALLSIGN, "Rook");
    }

    public DiscordText put(String name, String value) {
        String shown = shown(value);
        plain.put(name, shown);
        markdown.put(name, escaped(shown));
        return this;
    }

    public DiscordText putMarkdown(String name, String text) {
        plain.put(name, text);
        markdown.put(name, text);
        return this;
    }

    // for a text Discord shows as it is, such as a footer
    public String plain(Message text) {
        return filled(text, plain, UnaryOperator.identity());
    }

    public String markdown(Message text) {
        return filled(text, markdown, DiscordText::escaped);
    }

    // leaves out a line where every placeholder is empty
    public List<String> lines(List<Message> lines) {
        List<String> shown = new ArrayList<>(lines.size());
        for (Message line : lines) {
            List<String> values = PLACEHOLDER
                    .matcher(line.text())
                    .results()
                    .map(used -> value(used.group(1), plain).orElse(used.group()))
                    .toList();
            if (values.isEmpty() || !values.stream().allMatch(String::isEmpty)) {
                shown.add(markdown(line));
            }
        }
        return shown;
    }

    static String cut(String text, int max) {
        if (text.length() <= max) {
            return text;
        }
        if (max <= 0) {
            return "";
        }
        int end = max - 1;
        if (end > 0 && Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }
        int escape = end;
        while (escape > 0 && text.charAt(escape - 1) == '\\') {
            escape--;
        }
        boolean cutsAnEscape = (end - escape) % 2 == 1;
        return text.substring(0, cutsAnEscape ? end - 1 : end) + "…";
    }

    // in one pass, so nothing in a value is read as a placeholder
    private String filled(Message text, Map<String, String> values, UnaryOperator<String> escape) {
        return FILLED.matcher(text.text())
                .replaceAll(used -> Matcher.quoteReplacement(filled(used, values, escape)))
                .strip();
    }

    private String filled(MatchResult used, Map<String, String> values, UnaryOperator<String> escape) {
        String rook = used.group("rook");
        if (rook != null) {
            return value(rook, values).orElse(used.group());
        }
        String value = serverPlaceholders.apply(used.group());
        return value.equals(used.group()) ? value : escape.apply(shown(value));
    }

    private static String shown(String value) {
        return cut(CONTROL.matcher(value).replaceAll(" "), MAX_VALUE_LENGTH);
    }

    private static String escaped(String shown) {
        return MARKDOWN.matcher(shown).replaceAll("\\\\$0");
    }

    private static Optional<String> value(String name, Map<String, String> values) {
        return Optional.ofNullable(values.get(name.toLowerCase(Locale.ROOT)));
    }
}
