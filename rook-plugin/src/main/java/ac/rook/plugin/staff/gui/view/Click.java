/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.view;

import ac.rook.core.config.message.Message;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

public interface Click {

    Player viewer();

    void open(Gui<?> gui);

    void back();

    void close();

    // reads the GUI's values again
    void refresh();

    // runs work off the server thread, then the rest on the viewer's thread if they still see the GUI
    void work(Runnable work, Runnable then);

    // closes the GUI, and gives the next chat message of the viewer on their thread. The GUI opens again after it, also
    // where they type cancel, unless another GUI was opened
    void prompt(Message question, Consumer<String> typed);
}
