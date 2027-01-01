/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.info;

import ac.rook.api.mitigation.RookMitigation;
import ac.rook.api.user.RookUser;
import ac.rook.api.user.RookUsers;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.InfoText;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.command.argument.Arguments;
import ac.rook.plugin.text.MitigationText;
import ac.rook.plugin.text.Placeholders;
import ac.rook.plugin.text.PlainText;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

final class InfoCommand implements RookCommand {

    static final CommandInfo INFO =
            CommandInfo.of("info", "Show what Rook knows about a player").argument(Arguments.player("player"));

    private static final int MAX_BRAND_LENGTH = 64;
    // Options.percentValueLabel cuts the fraction off, and the game shows a sensitivity of 0.5 as 100%
    private static final int SENSITIVITY_PERCENT = 200;
    private static final double MEASURING_ERROR = 0.01;

    private final ConfigHolder config;
    private final RookUsers users;

    InfoCommand(ConfigHolder config, RookUsers users) {
        this.config = config;
        this.users = users;
    }

    @Override
    public void run(CommandCall call) {
        InfoText text = config.current().messages().command().info();
        Player player = call.player("player");
        Optional<RookUser> user = users.byPlayer(player);
        if (user.isEmpty()) {
            call.fail(text.notChecked(), "player", player.getName());
            return;
        }
        List<Component> lines = new ArrayList<>();
        addClient(lines, text, user.get());
        lines.add(sensitivity(text, user.get().sensitivity()));
        lines.add(Placeholders.message(
                text.flags(), "flags", Integer.toString(user.get().flagCount())));
        addMitigations(lines, text, user.get().mitigations().active());
        call.reply(Component.join(JoinConfiguration.newlines(), lines));
    }

    private static void addClient(List<Component> lines, InfoText text, RookUser user) {
        lines.add(Placeholders.message(text.title(), "player", user.name()));
        lines.add(Placeholders.message(
                text.version(), "version", user.clientVersion().name()));
        user.brand()
                .map(brand -> PlainText.brand(brand, MAX_BRAND_LENGTH))
                .filter(brand -> !brand.isBlank())
                .ifPresent(brand -> lines.add(Placeholders.message(text.client(), "client", brand)));
        if (!user.mods().isEmpty()) {
            lines.add(Placeholders.message(text.mods(), "mods", String.join(", ", user.mods())));
        }
        user.latency()
                .ifPresent(
                        ping -> lines.add(Placeholders.message(text.ping(), "ping", Long.toString(ping.toMillis()))));
    }

    private static Component sensitivity(InfoText text, OptionalDouble sensitivity) {
        if (sensitivity.isEmpty()) {
            return Placeholders.message(text.sensitivityUnknown());
        }
        long percent = (long) (sensitivity.getAsDouble() * SENSITIVITY_PERCENT + MEASURING_ERROR);
        return Placeholders.message(text.sensitivity(), "sensitivity", Long.toString(percent));
    }

    private static void addMitigations(List<Component> lines, InfoText text, List<RookMitigation> active) {
        if (active.isEmpty()) {
            lines.add(Placeholders.message(text.noMitigations()));
            return;
        }
        lines.add(Placeholders.message(text.mitigations()));
        active.forEach(mitigation -> lines.add(mitigation(text, mitigation)));
    }

    private static Component mitigation(InfoText text, RookMitigation mitigation) {
        return Placeholders.message(
                mitigation.factor() > 0 ? text.mitigationScaled() : text.mitigation(),
                "mitigation",
                MitigationText.name(mitigation),
                "percent",
                Long.toString(MitigationText.changePercent(mitigation)),
                "source",
                MitigationText.source(mitigation),
                "left",
                left(text, mitigation));
    }

    private static String left(InfoText text, RookMitigation mitigation) {
        return Placeholders.plain(MitigationText.left(mitigation)
                .map(time -> Placeholders.message(text.left(), "time", time))
                .orElseGet(() -> Placeholders.message(text.noEnd())));
    }
}
