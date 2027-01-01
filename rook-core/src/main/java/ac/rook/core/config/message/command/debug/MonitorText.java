/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command.debug;

import ac.rook.core.config.message.Message;

import static ac.rook.core.config.message.Prefix.LABEL;

public record MonitorText(Message measuring, Message total, Message part, Message none) {

    public static final MonitorText DEFAULT = new MonitorText(
            LABEL.line("Measuring CPU usage for <rk_seconds> seconds"),
            LABEL.line(
                    "CPU usage: <mark><rk_percent>%<label> of one core, <mark><rk_micros> µs<label> per player per tick (<rk_players>"
                            + " player(s), <rk_seconds> seconds)",
                    "samples"),
            Message.of("<label>  <rk_part>: <mark><rk_percent>%<label>, <rk_micros> µs"),
            LABEL.line("No players online"));
}
