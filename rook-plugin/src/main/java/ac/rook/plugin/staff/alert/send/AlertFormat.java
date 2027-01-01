/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.send;

import ac.rook.api.alert.RookAlertSnapshot;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.alert.AlertText;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AlertFormat {

    private final ConfigHolder config;

    public AlertFormat(ConfigHolder config) {
        this.config = config;
    }

    public Component chat(RookAlertSnapshot alert) {
        return chat(alert, line(alert));
    }

    // with the alert's server where that is not this one
    public Component chat(RookAlertSnapshot alert, String here) {
        return chat(alert, line(alert, here));
    }

    public String console(RookAlertSnapshot alert) {
        return withDetails(alert, Placeholders.plain(line(alert)));
    }

    public String console(RookAlertSnapshot alert, String here) {
        return withDetails(alert, Placeholders.plain(line(alert, here)));
    }

    private Component chat(RookAlertSnapshot alert, Component line) {
        Component shown = line.hoverEvent(hover(alert));
        String player = value(alert, "player");
        return player.isEmpty() ? shown : shown.clickEvent(ClickEvent.copyToClipboard(player));
    }

    private String withDetails(RookAlertSnapshot alert, String line) {
        if (value(alert, "details").isEmpty()) {
            return line;
        }
        Message console = text().console();
        return Placeholders.plain(Placeholders.message(
                console, TagResolver.resolver(tags(console, alert), Placeholders.tag("line", line))));
    }

    private Component line(RookAlertSnapshot alert, String here) {
        String server = value(alert, "server");
        if (server.isEmpty() || server.equals(here)) {
            return line(alert);
        }
        Message other = text().otherServer();
        return Placeholders.message(
                other, TagResolver.resolver(tags(other, alert), Placeholders.tag("line", line(alert))));
    }

    private Component line(RookAlertSnapshot alert) {
        AlertText text = text();
        Message line = switch (alert.feed()) {
            case CHECKS, VERBOSE -> text.line(!value(alert, "reason").isEmpty(), combines(alert, "flags"));
            case MITIGATIONS -> text.mitigation().line(combines(alert, "count"));
            case CONNECTION -> text.connection().line(combines(alert, "count"));
        };
        return Placeholders.message(line, tags(line, alert));
    }

    private static boolean combines(RookAlertSnapshot alert, String count) {
        String times = value(alert, count);
        return !times.isEmpty() && !times.equals("1");
    }

    private Component hover(RookAlertSnapshot alert) {
        List<Component> shown = new AlertHover(text())
                .lines(alert).stream()
                        .map(line -> Placeholders.message(line, tags(line, alert)))
                        .toList();
        return Component.join(JoinConfiguration.newlines(), shown);
    }

    // a value the alert does not have is empty
    private static TagResolver tags(Message message, RookAlertSnapshot alert) {
        Map<String, String> values = new HashMap<>(alert.values());
        message.used().forEach(name -> values.putIfAbsent(name, ""));
        return Placeholders.tags(values);
    }

    private static String value(RookAlertSnapshot alert, String name) {
        return alert.values().getOrDefault(name, "");
    }

    private AlertText text() {
        return config.current().messages().alert();
    }
}
