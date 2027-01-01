/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.gui;

import ac.rook.core.config.message.gui.player.PlayerText;
import ac.rook.core.config.message.gui.player.PlayersText;
import ac.rook.core.config.message.gui.player.ProfileText;
import ac.rook.core.config.message.gui.record.RecorderText;
import ac.rook.core.config.message.gui.record.RecordingText;
import ac.rook.core.config.message.gui.record.RecordingsText;
import ac.rook.core.config.message.gui.record.ReplayInviteGuiText;
import ac.rook.core.config.message.gui.record.ReplayOptionsText;
import ac.rook.core.config.message.gui.record.ReplayStatusText;

public record GuiText(
        ControlsText controls,
        HomeText home,
        PlayersText players,
        PlayerText player,
        ProfileText profile,
        RecorderText record,
        RecordingsText recordings,
        RecordingText recording,
        ReplayOptionsText replayOptions,
        ReplayInviteGuiText replayInvite,
        ReplayStatusText replayStatus) {

    public static final GuiText DEFAULT = new GuiText(
            ControlsText.DEFAULT,
            HomeText.DEFAULT,
            PlayersText.DEFAULT,
            PlayerText.DEFAULT,
            ProfileText.DEFAULT,
            RecorderText.DEFAULT,
            RecordingsText.DEFAULT,
            RecordingText.DEFAULT,
            ReplayOptionsText.DEFAULT,
            ReplayInviteGuiText.DEFAULT,
            ReplayStatusText.DEFAULT);
}
