/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.text;

import ac.rook.core.alert.CheckAlert;
import ac.rook.core.config.message.Message;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.Map;
import java.util.regex.Pattern;

public final class Placeholders {

    private static final String PREFIX = "rk_";
    private static final String PLAYER = "player";
    // what a command reads as one word, and no switch such as -s
    private static final Pattern PLAIN_NAME = Pattern.compile("[\\w.+][\\w.+-]*");
    private static final MiniMessage STANDARD = MiniMessage.miniMessage();
    private static final MiniMessage MESSAGES = MiniMessage.builder()
            .tags(TagResolver.resolver(TagResolver.standard(), Palette.tags(), tag(Message.CALLSIGN, "Rook")))
            .build();

    private Placeholders() {}

    public static Component message(Message message, String... placeholders) {
        return message(message, tags(placeholders));
    }

    public static Component message(Message message, TagResolver placeholders) {
        return MESSAGES.deserialize(message.text(), placeholders);
    }

    public static String plain(Message message) {
        return plain(message(message));
    }

    public static String plain(Component text) {
        return PlainTextComponentSerializer.plainText().serialize(text);
    }

    public static TagResolver tags(Map<String, String> placeholders) {
        TagResolver.Builder tags = TagResolver.builder();
        placeholders.forEach((name, value) -> tags.resolver(tag(name, value)));
        return tags.build();
    }

    // a value is text and never parsed, so no tag in it does anything
    public static TagResolver tag(String name, String value) {
        return Placeholder.unparsed(PREFIX + name, value);
    }

    public static TagResolver tag(String name, Component value) {
        return Placeholder.component(PREFIX + name, value);
    }

    public static String command(String template, CheckAlert alert) {
        String filled = fill(template, PLAYER, commandTarget(alert));
        for (Map.Entry<String, String> placeholder : alert.placeholders().entrySet()) {
            filled = fill(filled, placeholder.getKey(), placeholder.getValue());
        }
        return filled;
    }

    // a command may read @a, * or -s as something else than the name of a player
    private static String commandTarget(CheckAlert alert) {
        return PLAIN_NAME.matcher(alert.player()).matches()
                ? alert.player()
                : alert.uniqueId().toString();
    }

    public static String fill(String template, String name, String value) {
        return template.replace("%" + PREFIX + name + "%", value);
    }

    private static TagResolver tags(String... placeholders) {
        TagResolver.Builder tags = TagResolver.builder();
        for (int index = 0; index + 1 < placeholders.length; index += 2) {
            tags.resolver(tag(placeholders[index], placeholders[index + 1]));
        }
        return tags.build();
    }
}
