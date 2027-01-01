/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.gui;

import ac.rook.core.config.message.Message;

public record ControlsText(
        Message back,
        Message close,
        Message nextPage,
        Message previousPage,
        Message page,
        Message open,
        Message toggle,
        Message change,
        Message chosen,
        Message option,
        Message confirm,
        Message enabled,
        Message disabled,
        Message loading,
        Message failed,
        Message locked,
        Message cancel,
        Message stopped) {

    public static final ControlsText DEFAULT = new ControlsText(
            Message.of("<name>Back"),
            Message.of("<off>Close"),
            Message.of("<name>Next page"),
            Message.of("<name>Previous page"),
            Message.of("<name>Page <mark><rk_page> <name>of <mark><rk_pages>"),
            Message.of("<mark>» <body>Click to open"),
            Message.of("<mark>» <body>Click to switch"),
            Message.of("<mark>» <body>Click to change"),
            Message.of("<mark>» <name><rk_option>"),
            Message.of("<divider>- <body><rk_option>"),
            Message.of("<mark>» <body>Shift click to confirm"),
            Message.of("<on>On"),
            Message.of("<off>Off"),
            Message.of("<body>Loading"),
            Message.of("<off>Failed to load"),
            Message.of("<off>No permission"),
            Message.of("<body>Type <name>cancel <body>to go back"),
            Message.of("<off>Failed to change this: cancelled by <rk_plugin>"));
}
