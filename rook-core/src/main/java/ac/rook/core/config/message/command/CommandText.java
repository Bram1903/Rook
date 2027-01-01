/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.command.alerts.AlertsText;
import ac.rook.core.config.message.command.alerts.ConnectionText;
import ac.rook.core.config.message.command.alerts.MitigationsText;
import ac.rook.core.config.message.command.alerts.TestText;
import ac.rook.core.config.message.command.alerts.VerboseText;
import ac.rook.core.config.message.command.debug.DebugText;
import ac.rook.core.config.message.command.record.RecordText;
import ac.rook.core.config.message.command.replay.ReplayText;

import static ac.rook.core.config.message.Prefix.OFF;

public record CommandText(
        HelpText help,
        Message notOnline,
        Message unknownWord,
        AlertsText alerts,
        VerboseText verbose,
        MitigationsText mitigations,
        ConnectionText connection,
        TestText test,
        RecordText record,
        ReplayText replay,
        DebugText debug,
        InfoText info,
        ModsText mods,
        ReloadText reload,
        WebhookText webhook) {

    public static final CommandText DEFAULT = new CommandText(
            HelpText.DEFAULT,
            OFF.line("<rk_player> is not online"),
            OFF.line("Unknown <rk_argument>: <rk_value>"),
            AlertsText.DEFAULT,
            VerboseText.DEFAULT,
            MitigationsText.DEFAULT,
            ConnectionText.DEFAULT,
            TestText.DEFAULT,
            RecordText.DEFAULT,
            ReplayText.DEFAULT,
            DebugText.DEFAULT,
            InfoText.DEFAULT,
            ModsText.DEFAULT,
            ReloadText.DEFAULT,
            WebhookText.DEFAULT);
}
