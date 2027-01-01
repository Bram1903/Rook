/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.debug;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.debug.MonitorText;
import ac.rook.plugin.diagnostics.monitor.Monitor;
import ac.rook.plugin.diagnostics.monitor.MonitorReading;
import ac.rook.plugin.diagnostics.monitor.MonitoredPart;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;

import java.util.Locale;

final class MonitorCommand implements RookCommand {

    static final CommandInfo INFO = CommandInfo.of("debug monitor", "Measure the CPU usage of Rook");

    private final ConfigHolder config;
    private final Monitor monitor;

    MonitorCommand(ConfigHolder config, Monitor monitor) {
        this.config = config;
        this.monitor = monitor;
    }

    @Override
    public void run(CommandCall call) {
        MonitorText text = config.current().messages().command().debug().monitor();
        call.reply(text.measuring(), "seconds", Long.toString(Monitor.SPAN.toSeconds()));
        monitor.measure(measured ->
                measured.ifPresentOrElse(reading -> reply(call, text, reading), () -> call.reply(text.none())));
    }

    private static void reply(CommandCall call, MonitorText text, MonitorReading reading) {
        call.reply(
                text.total(),
                "percent",
                percent(reading.cores()),
                "micros",
                micros(reading, reading.cores()),
                "seconds",
                Long.toString(reading.measured().toSeconds()),
                "players",
                String.format(Locale.ROOT, "%.0f", reading.players()),
                "samples",
                Integer.toString(reading.samples()));
        for (MonitoredPart part : MonitoredPart.values()) {
            double cores = reading.cores(part);
            call.reply(
                    text.part(),
                    "part",
                    part.displayName(),
                    "percent",
                    percent(cores),
                    "micros",
                    micros(reading, cores));
        }
    }

    private static String percent(double cores) {
        return String.format(Locale.ROOT, "%.1f", cores * 100);
    }

    private static String micros(MonitorReading reading, double cores) {
        return String.format(Locale.ROOT, "%.1f", reading.microsPerPlayerTick(cores));
    }
}
