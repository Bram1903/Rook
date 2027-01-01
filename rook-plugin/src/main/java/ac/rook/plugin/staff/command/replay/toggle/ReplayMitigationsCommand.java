/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.replay.toggle;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.replay.ReplayMitigationText;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;

import java.util.UUID;

public final class ReplayMitigationsCommand implements RookCommand {

    public static final CommandInfo INFO = CommandInfo.of("replay mitigations", "Toggle mitigations in replays")
            .playerOnly();

    private final ConfigHolder config;
    private final AlertViewers viewers;

    public ReplayMitigationsCommand(ConfigHolder config, AlertViewers viewers) {
        this.config = config;
        this.viewers = viewers;
    }

    @Override
    public void run(CommandCall call) {
        UUID viewer = call.player().getUniqueId();
        viewers.replayMitigations().toggle(viewer);
        boolean on = viewers.replayMitigations().on(viewer);
        ReplayMitigationText text =
                config.current().messages().command().replay().mitigation();
        call.reply(on ? text.enabled() : text.disabled());
    }
}
