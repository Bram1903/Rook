/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.gui;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.Prefix;

public record HomeText(
        Message title,
        Message about,
        Message version,
        Message update,
        Message server,
        Message find,
        Message findHint,
        Message findPrompt,
        Message record,
        Message recordPrompt,
        Message alerts,
        Message alertsInfo,
        Message verbose,
        Message verboseInfo,
        Message mitigations,
        Message mitigationsInfo,
        Message connections,
        Message connectionsInfo,
        Message replayMitigations,
        Message replayMitigationsInfo) {

    public static final HomeText DEFAULT = new HomeText(
            Message.of("<heading>♜ <rk_callsign>"),
            Message.of("<mark>♜ <name><rk_callsign>"),
            Message.of("<body>Version: <name><rk_version>"),
            Message.of("<notice>Version <rk_version> is available"),
            Message.of("<body>Server: <name><rk_server>"),
            Message.of("<name>Find a player"),
            Message.of("<mark>» <body>Click, then type a name in chat"),
            Prefix.LABEL.line("Type a player name or part of it"),
            Message.of("<name>Record a player"),
            Prefix.LABEL.line("Type the name of the player to record"),
            Message.of("<name>Alerts: <rk_state>"),
            Message.of("<body>When a player fails a check"),
            Message.of("<name>Verbose: <rk_state>"),
            Message.of("<body>Every single flag"),
            Message.of("<name>Mitigation alerts: <rk_state>"),
            Message.of("<body>When a player is limited after a flag"),
            Message.of("<name>Connection alerts: <rk_state>"),
            Message.of("<body>When Rook cancels something because of the connection"),
            Message.of("<name>Replay mitigations: <rk_state>"),
            Message.of("<body>What Rook cancelled, shown during replays"));
}
