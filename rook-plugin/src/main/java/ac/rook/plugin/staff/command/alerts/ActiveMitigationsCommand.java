/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.alerts;

import ac.rook.api.check.RookCheck;
import ac.rook.api.mitigation.RookMitigation;
import ac.rook.api.user.RookUsers;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.DurationText;
import ac.rook.core.config.message.command.alerts.MitigationsText;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.command.argument.Arguments;
import org.bukkit.plugin.Plugin;

import java.util.List;

final class ActiveMitigationsCommand implements RookCommand {

    static final CommandInfo INFO = CommandInfo.of("mitigations show", "Show a player's active mitigations")
            .argument(Arguments.player("player"));

    private final ConfigHolder config;
    private final RookUsers users;

    ActiveMitigationsCommand(ConfigHolder config, RookUsers users) {
        this.config = config;
        this.users = users;
    }

    @Override
    public void run(CommandCall call) {
        MitigationsText text = config.current().messages().command().mitigations();
        List<RookMitigation> active = users.byPlayer(call.player("player"))
                .map(user -> user.mitigations().active())
                .orElse(List.of());
        if (active.isEmpty()) {
            call.reply(text.none(), "player", call.playerName("player"));
        }
        for (RookMitigation mitigation : active) {
            String name = MitigationType.valueOf(mitigation.type().name()).displayName();
            call.reply(text.active(), "mitigation", name, "left", left(mitigation), "source", source(mitigation));
        }
    }

    private static String left(RookMitigation mitigation) {
        return mitigation
                .remaining()
                .map(left -> DurationText.text(left.plusSeconds(1)))
                .orElse("now");
    }

    private static String source(RookMitigation mitigation) {
        return mitigation
                .check()
                .map(RookCheck::name)
                .or(() -> mitigation.plugin().map(Plugin::getName))
                .orElse("");
    }
}
