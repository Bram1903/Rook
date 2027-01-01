/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.gui.record;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.Prefix;

public record RecorderText(
        Message title,
        Message name,
        Message recorded,
        Message everyPlayer,
        Message waiting,
        Message notRecorded,
        Message label,
        Message legit,
        Message cheating,
        Message unknown,
        Message choose,
        Message chosen,
        Message mitigations,
        Message mitigationsOn,
        Message mitigationsOff,
        Message start,
        Message startKick,
        Message startWait,
        Message shadow,
        Message shadowInfo,
        Message note,
        Message noteInfo,
        Message notePrompt,
        Message stop,
        Message stopInfo,
        Message cancel,
        Message cancelInfo) {

    public static final RecorderText DEFAULT = new RecorderText(
            Message.of("<heading>Record <rk_player>"),
            Message.of("<name><rk_player>"),
            Message.of("<body>Recorded as <name><rk_label>"),
            Message.of("<body>Recorded automatically"),
            Message.of("<body>Will be recorded as <name><rk_label>"),
            Message.of("<body>Not recorded"),
            Message.of("<name>Record as <rk_label>"),
            Message.of("<body>The player is not cheating"),
            Message.of("<body>The player is cheating and will not be punished"),
            Message.of("<body>Not known yet"),
            Message.of("<mark>» <body>Click to choose"),
            Message.of("<on>Chosen"),
            Message.of("<name>Mitigations"),
            Message.of("on"),
            Message.of("off, only flags"),
            Message.of("<name>Start recording"),
            Message.of("<body>Kicks the player and records them when they rejoin"),
            Message.of("<body>Records the player if they join within two minutes"),
            Message.of("<name>Record without kicking"),
            Message.of("<body>Recorded as unknown, with mitigations on"),
            Message.of("<name>Add a note"),
            Message.of("<body>Added to the recording at this moment"),
            Prefix.LABEL.line("Type the note"),
            Message.of("<name>Stop recording"),
            Message.of("<body>Stops and saves the recording"),
            Message.of("<name>Cancel"),
            Message.of("<body>The player will not be recorded"));
}
