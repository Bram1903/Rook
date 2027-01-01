/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message;

import ac.rook.core.config.message.alert.AlertText;
import ac.rook.core.config.message.command.CommandText;
import ac.rook.core.config.message.gui.GuiText;

public record Messages(
        AlertText alert, DisconnectText disconnect, NoticeText notice, CommandText command, GuiText gui) {

    public static final Messages DEFAULT = new Messages(
            AlertText.DEFAULT, DisconnectText.DEFAULT, NoticeText.DEFAULT, CommandText.DEFAULT, GuiText.DEFAULT);
}
