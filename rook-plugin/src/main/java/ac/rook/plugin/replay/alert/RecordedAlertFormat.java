/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.alert;

import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.alert.hover.HoverText;
import ac.rook.core.config.message.command.replay.ReplayAlertText;
import ac.rook.core.config.message.command.replay.ReplayChatText;
import ac.rook.core.config.message.command.replay.ReplayText;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.recording.PluginEntry;
import ac.rook.core.recording.chat.ChatLine;
import ac.rook.core.replay.playback.alert.RecordedAlert;
import ac.rook.core.replay.playback.alert.RecordedAlerts;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.text.Placeholders;
import ac.rook.plugin.text.PlainText;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public final class RecordedAlertFormat {

    private final ConfigHolder config;
    private final CheckRegistry checks;
    private final MitigationFormat mitigations;

    public RecordedAlertFormat(ConfigHolder config, CheckRegistry checks) {
        this.config = config;
        this.checks = checks;
        this.mitigations = new MitigationFormat(config);
    }

    public Component chat(RecordedAlert alert) {
        long seconds = TimeUnit.NANOSECONDS.toSeconds(RecordedAlerts.seekTime(alert));
        Component line = switch (alert) {
            case RecordedAlert.Flags flags -> flags(flags);
            case RecordedAlert.Entry entry -> entry(entry.nanos(), entry.entry());
            case RecordedAlert.Punishment punishment -> punishment(punishment);
            case RecordedAlert.Chat chat -> chat(chat);
            case RecordedAlert.Mitigated mitigated -> mitigations.line(mitigated);
        };
        return line.clickEvent(ClickEvent.runCommand("/rook replay seek " + seconds));
    }

    public Component next(RecordedAlert.Flags flags) {
        return line(text().barFlag(), flags);
    }

    public Component line(Message message, RecordedAlert.Flags flags) {
        return Placeholders.message(message, "check", name(flags), "time", ReplayTime.text(flags.nanos()));
    }

    public Icon icon(Message name, RecordedAlert.Flags flags) {
        Icon icon = Icon.of(Material.PAPER, line(name, flags));
        for (Component line : details(flags)) {
            icon = icon.line(line);
        }
        return icon;
    }

    private Component punishment(RecordedAlert.Punishment punishment) {
        return Placeholders.message(
                        text().alert().punishment(),
                        "time",
                        ReplayTime.text(punishment.nanos()),
                        "punishment",
                        punishment.type().displayName(),
                        "run",
                        punishment.run())
                .hoverEvent(Placeholders.message(text().alert().seek()));
    }

    private Component chat(RecordedAlert.Chat chat) {
        ReplayChatText text = text().chat();
        ChatLine line = chat.line();
        Message message = switch (line.kind()) {
            case TYPED -> text.typed();
            case SHOWN -> line.sender().isEmpty() ? text.shown() : text.sent();
        };
        return message(message, chat.nanos(), line.sender(), line.message())
                .hoverEvent(Placeholders.message(text().alert().seek()));
    }

    private static Component message(Message message, long nanos, String sender, String written) {
        return Placeholders.message(message, "time", ReplayTime.text(nanos), "sender", sender, "message", written);
    }

    private Component entry(long nanos, PluginEntry entry) {
        List<Component> hover = new ArrayList<>(data(entry.data()));
        hover.add(Placeholders.message(text().alert().seek()));
        return line(nanos, entry).hoverEvent(Component.join(JoinConfiguration.newlines(), hover));
    }

    private Component line(long nanos, PluginEntry entry) {
        ReplayAlertText alert = text().alert();
        String time = ReplayTime.text(nanos);
        if (entry.type() == PluginEntry.Type.CHAT) {
            return message(text().chat().sent(), nanos, entry.name(), entry.details());
        }
        return Placeholders.message(
                alert.entry(),
                "time",
                time,
                "source",
                entry.source(),
                "name",
                entry.name(),
                "details",
                entry.details());
    }

    private Component flags(RecordedAlert.Flags flags) {
        ReplayAlertText alert = text().alert();
        return Placeholders.message(
                        flags.count() > 1 ? alert.combined() : alert.flag(),
                        "time",
                        ReplayTime.text(flags.nanos()),
                        "check",
                        name(flags),
                        "level",
                        Integer.toString(flags.level()),
                        "flags",
                        Integer.toString(flags.count()))
                .hoverEvent(Component.join(JoinConfiguration.newlines(), details(flags)));
    }

    private List<Component> details(RecordedAlert.Flags flags) {
        HoverText hover = config.current().messages().alert().hover();
        ReplayAlertText alert = text().alert();
        List<Component> lines = new ArrayList<>();
        info(flags)
                .ifPresent(check ->
                        lines.add(Placeholders.message(hover.description(), "description", check.description())));
        if (!flags.reason().isEmpty()) {
            lines.add(Placeholders.message(alert.reason(), "reason", flags.reason()));
        }
        if (!flags.details().isEmpty()) {
            lines.add(Placeholders.message(hover.detail(), "details", flags.details()));
        }
        lines.addAll(data(flags.data()));
        if (!flags.mitigations().isEmpty()) {
            lines.add(Placeholders.message(alert.mitigations(), "mitigations", words(flags.mitigations())));
        }
        lines.add(Component.empty());
        lines.add(Placeholders.message(alert.seek()));
        return lines;
    }

    private List<Component> data(Map<String, String> data) {
        return data.entrySet().stream()
                .map(each ->
                        Placeholders.message(text().alert().data(), "key", each.getKey(), "value", each.getValue()))
                .toList();
    }

    private static String words(Set<Mitigation> mitigations) {
        return mitigations.stream().map(each -> PlainText.words(each.name())).collect(Collectors.joining(", "));
    }

    private String name(RecordedAlert.Flags flags) {
        return info(flags).map(CheckInfo::name).orElseGet(() -> (flags.source() + " " + flags.check()).strip());
    }

    // empty for a check this build does not have, and for another anticheat's
    private Optional<CheckInfo> info(RecordedAlert.Flags flags) {
        return checks.infos().stream()
                .filter(check -> flags.source().isEmpty() && check.configName().equals(flags.check()))
                .findFirst();
    }

    private ReplayText text() {
        return config.current().messages().command().replay();
    }
}
