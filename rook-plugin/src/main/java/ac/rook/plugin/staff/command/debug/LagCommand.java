/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.debug;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.debug.DebugText;
import ac.rook.core.config.message.command.debug.LagText;
import ac.rook.plugin.diagnostics.lag.DebugLag;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.command.argument.Arguments;
import ac.rook.plugin.staff.command.argument.type.NumberArgument;
import org.bukkit.entity.Player;

final class LagCommand implements RookCommand {

    private static final String PLAYER = "player";
    private static final String MILLISECONDS = "milliseconds";
    private static final String JITTER = "jitter";
    private static final String OFF = "off";
    private static final NumberArgument ROUND_TRIP = Arguments.number(
                    MILLISECONDS, 1, 2000, 50, 100, 200, 300, 500, 1000)
            .or(OFF)
            .optional();

    static final CommandInfo INFO = CommandInfo.of("debug lag", "Add lag to a player for testing")
            .argument(Arguments.leading(Arguments.player(PLAYER), ROUND_TRIP))
            .argument(ROUND_TRIP)
            .argument(Arguments.number(JITTER, 0, 1000, 0, 10, 25, 50, 100).optional());

    private final ConfigHolder config;
    private final DebugLag lag;

    LagCommand(ConfigHolder config, DebugLag lag) {
        this.config = config;
        this.lag = lag;
    }

    @Override
    public void run(CommandCall call) {
        DebugText text = config.current().messages().command().debug();
        Player player;
        if (call.has(PLAYER)) {
            player = call.player(PLAYER);
        } else if (call.sender() instanceof Player sender) {
            player = sender;
        } else {
            call.fail(text.playersOnly());
            return;
        }
        if (!call.has(MILLISECONDS)) {
            replyCurrent(call, text.lag(), player);
        } else if (call.text(MILLISECONDS).equals(OFF)) {
            remove(call, text.lag(), player);
        } else {
            set(call, text.lag(), player);
        }
    }

    private void replyCurrent(CommandCall call, LagText text, Player player) {
        String name = player.getName();
        lag.of(player)
                .ifPresentOrElse(
                        current -> call.reply(text.current(), placeholders(name, current)),
                        () -> call.reply(text.none(), PLAYER, name));
    }

    private void remove(CommandCall call, LagText text, Player player) {
        lag.remove(player);
        call.reply(text.removed(), PLAYER, player.getName());
    }

    private void set(CommandCall call, LagText text, Player player) {
        int milliseconds = call.number(MILLISECONDS);
        int jitter = call.has(JITTER) ? call.number(JITTER) : 0;
        DebugLag.Lag added = new DebugLag.Lag(milliseconds, jitter);
        lag.set(player, added);
        call.reply(text.added(), placeholders(player.getName(), added));
    }

    private static String[] placeholders(String name, DebugLag.Lag lag) {
        return new String[] {
            PLAYER, name,
            MILLISECONDS, Integer.toString(lag.milliseconds()),
            JITTER, Integer.toString(lag.jitter())
        };
    }
}
