/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.punishment;

import ac.rook.core.config.section.ConfigSection;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record PunishmentCommand(PunishmentType type, String text) {

    static final String BAN = "ban";

    private static final Map<String, PunishmentCommand> DEFAULTS = Map.of(
            "kick",
            new PunishmentCommand(PunishmentType.KICK, "kick %rk_player% Unfair advantage"),
            BAN,
            new PunishmentCommand(PunishmentType.BAN, "ban %rk_player% Unfair advantage"));

    private static final Pattern PREFIXED = Pattern.compile("\\[([^]]*)]\\s*(.*)", Pattern.DOTALL);

    public static Map<String, PunishmentCommand> readAll(ConfigSection commands) {
        Map<String, PunishmentCommand> read = new LinkedHashMap<>();
        commands.texts().forEach((name, written) -> read.put(name, read(commands, name, written)));
        DEFAULTS.forEach((name, command) ->
                read.putIfAbsent(name, firstOf(command.type(), read).orElse(command)));
        return read;
    }

    private static Optional<PunishmentCommand> firstOf(PunishmentType type, Map<String, PunishmentCommand> commands) {
        return commands.values().stream()
                .filter(command -> command.type() == type)
                .findFirst();
    }

    private static PunishmentCommand read(ConfigSection commands, String name, String written) {
        Matcher prefixed = PREFIXED.matcher(written);
        if (!prefixed.matches()) {
            return new PunishmentCommand(type(name).orElse(PunishmentType.COMMAND), written);
        }
        Optional<PunishmentType> type = type(prefixed.group(1));
        if (type.isEmpty()) {
            commands.report(name, "expected [warning], [mute], [kick] or [ban]");
        }
        return new PunishmentCommand(type.orElse(PunishmentType.COMMAND), prefixed.group(2));
    }

    private static Optional<PunishmentType> type(String word) {
        return switch (word.toLowerCase(Locale.ROOT)) {
            case "warning" -> Optional.of(PunishmentType.WARNING);
            case "mute" -> Optional.of(PunishmentType.MUTE);
            case "kick" -> Optional.of(PunishmentType.KICK);
            case "ban" -> Optional.of(PunishmentType.BAN);
            default -> Optional.empty();
        };
    }
}
