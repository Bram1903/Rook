/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.discord;

import java.util.List;
import java.util.Map;

final class DiscordJson {

    private final StringBuilder json = new StringBuilder();

    private DiscordJson() {}

    static String of(Map<String, ?> object) {
        DiscordJson written = new DiscordJson();
        written.value(object);
        return written.json.toString();
    }

    private void value(Object value) {
        switch (value) {
            case Map<?, ?> object -> object(object);
            case List<?> list -> list(list);
            case Number number -> json.append(number);
            case Boolean bool -> json.append(bool);
            default -> text(value.toString());
        }
    }

    private void object(Map<?, ?> object) {
        json.append('{');
        String separator = "";
        for (Map.Entry<?, ?> entry : object.entrySet()) {
            json.append(separator);
            text(entry.getKey().toString());
            json.append(':');
            value(entry.getValue());
            separator = ",";
        }
        json.append('}');
    }

    private void list(List<?> list) {
        json.append('[');
        String separator = "";
        for (Object element : list) {
            json.append(separator);
            value(element);
            separator = ",";
        }
        json.append(']');
    }

    private void text(String text) {
        json.append('"');
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            switch (character) {
                case '"' -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                case '\n' -> json.append("\\n");
                default -> {
                    if (character < ' ' || Character.isSurrogate(character)) {
                        json.append("\\u%04x".formatted((int) character));
                    } else {
                        json.append(character);
                    }
                }
            }
        }
        json.append('"');
    }
}
