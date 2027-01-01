/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.recordings;

import ac.rook.core.config.DurationText;
import ac.rook.core.config.message.gui.GuiText;
import ac.rook.core.config.message.gui.record.RecordingText;
import ac.rook.core.config.message.gui.record.RecordingsText;
import ac.rook.core.recording.save.PluginSave;
import ac.rook.core.recording.save.SaveReason;
import ac.rook.core.recording.session.summary.SessionSummary;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.text.FileSize;
import ac.rook.plugin.text.Placeholders;
import ac.rook.plugin.text.TimeText;
import org.bukkit.Material;

import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.stream.Collectors;

// the icon of a recording in a list and in its GUI, and the hover where it is shared
record RecordingIcon(RecordingDetails recording, GuiText gui) {

    private static final int MAX_CHECKS = 5;

    Icon icon() {
        RecordingText text = gui.recording();
        Icon icon = Icon.of(material(), text.name(), "time", TimeText.of(recording.start()));
        icon = recording.length().isPresent()
                ? icon.line(
                        text.length(),
                        "length",
                        DurationText.text(recording.length().get().truncatedTo(ChronoUnit.SECONDS)))
                : icon.line(text.cutOff());
        icon = icon.line(text.size(), "size", FileSize.text(recording.bytes()))
                .line(text.kind(), "kind", kind(recording, gui.recordings()))
                .line(text.reason(), "reason", recording.name().word());
        if (recording.startedBy().isPresent()) {
            icon = icon.line(text.startedBy(), "staff", recording.startedBy().get());
        }
        if (recording.pluginSave().isPresent()) {
            PluginSave save = recording.pluginSave().get();
            icon = icon.line(text.savedBy(), "plugin", save.plugin(), "reason", save.reason());
        }
        if (recording.server().isPresent()) {
            icon = icon.line(text.server(), "server", recording.server().get());
        }
        icon = icon.gap();
        return recording.summary().isPresent()
                ? counts(icon, recording.summary().get(), text)
                : icon.line(text.notCounted());
    }

    static String kind(RecordingDetails recording, RecordingsText text) {
        return Placeholders.plain(recording.manual() ? text.manual() : text.automatic());
    }

    private static Icon counts(Icon icon, SessionSummary summary, RecordingText text) {
        Icon counted = icon.line(text.flags(), "count", Integer.toString(summary.totalFlags()));
        if (!summary.flags().isEmpty()) {
            String checks = summary.flags().entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                    .limit(MAX_CHECKS)
                    .map(check -> check.getKey() + " " + check.getValue())
                    .collect(Collectors.joining(", "));
            counted = counted.line(text.checks(), "checks", checks);
        }
        return counted.line(text.mitigations(), "count", Integer.toString(summary.mitigations()))
                .line(text.punishments(), "count", Integer.toString(summary.punishments()));
    }

    private Material material() {
        if (recording.manual()) {
            return Material.WRITABLE_BOOK;
        }
        return switch (SaveReason.of(recording.name().word())) {
            case PUNISHED, DISCONNECTED, PLUGIN -> Material.IRON_BARS;
            case FLAGGED -> Material.RED_BANNER;
            case MITIGATED -> Material.ORANGE_BANNER;
            case null, default -> Material.BOOK;
        };
    }
}
