/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.record;

import ac.rook.core.config.message.Message;
import ac.rook.plugin.recording.request.RecordingRequester;
import ac.rook.plugin.text.Placeholders;
import org.bukkit.entity.Player;

record GuiRequester(Player viewer, long nanos) implements RecordingRequester {

    @Override
    public String senderName() {
        return viewer.getName();
    }

    @Override
    public void reply(Message message, String... placeholders) {
        viewer.sendMessage(Placeholders.message(message, placeholders));
    }

    @Override
    public void fail(Message message, String... placeholders) {
        reply(message, placeholders);
    }
}
