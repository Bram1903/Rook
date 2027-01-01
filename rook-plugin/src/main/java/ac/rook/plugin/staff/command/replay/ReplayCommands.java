/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.replay;

import ac.rook.core.config.ConfigHolder;
import ac.rook.plugin.replay.Replays;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.command.RegisteredCommand;
import ac.rook.plugin.staff.command.replay.guest.InviteCommand;
import ac.rook.plugin.staff.command.replay.guest.JoinCommand;
import ac.rook.plugin.staff.command.replay.toggle.HudCommand;
import ac.rook.plugin.staff.command.replay.toggle.ReplayChatCommand;
import ac.rook.plugin.staff.command.replay.toggle.ReplayMitigationsCommand;

import java.util.List;

public final class ReplayCommands {

    private ReplayCommands() {}

    public static List<RegisteredCommand> of(ConfigHolder config, Replays replays, AlertViewers viewers) {
        return List.of(
                ReplayCommand.registered(replays),
                new RegisteredCommand(SeekCommand.INFO, new SeekCommand(replays)),
                new RegisteredCommand(InviteCommand.INFO, new InviteCommand(replays)),
                JoinCommand.registered(replays),
                new RegisteredCommand(HudCommand.INFO, new HudCommand(config, replays)),
                new RegisteredCommand(ReplayChatCommand.INFO, new ReplayChatCommand(config, viewers)),
                new RegisteredCommand(ReplayMitigationsCommand.INFO, new ReplayMitigationsCommand(config, viewers)),
                LeaveCommand.registered(config, replays));
    }
}
