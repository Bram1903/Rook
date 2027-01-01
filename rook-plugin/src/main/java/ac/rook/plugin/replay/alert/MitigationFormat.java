/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.alert;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.replay.ReplayMitigationText;
import ac.rook.core.config.message.command.replay.ReplayText;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.replay.playback.alert.Cancellation;
import ac.rook.core.replay.playback.alert.RecordedAlert;
import ac.rook.plugin.text.Placeholders;
import ac.rook.plugin.text.PlainText;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class MitigationFormat {

    private final ConfigHolder config;

    MitigationFormat(ConfigHolder config) {
        this.config = config;
    }

    Component line(RecordedAlert.Mitigated mitigated) {
        ReplayMitigationText text = text().mitigation();
        List<Component> hover = new ArrayList<>(details(mitigated, text));
        hover.add(Placeholders.message(text().alert().seek()));
        TagResolver placeholders = TagResolver.resolver(
                Placeholders.tag("time", ReplayTime.text(mitigated.nanos())),
                Placeholders.tag("mitigation", name(mitigated, text)),
                Placeholders.tag("times", Integer.toString(mitigated.count())));
        return Placeholders.message(mitigated.count() > 1 ? text.combined() : text.line(), placeholders)
                .hoverEvent(Component.join(JoinConfiguration.newlines(), hover));
    }

    private static Component name(RecordedAlert.Mitigated mitigated, ReplayMitigationText text) {
        return switch (mitigated) {
            case RecordedAlert.Stopped stopped ->
                Placeholders.message(text.stopped(), "action", action(stopped.cancellation()));
            case RecordedAlert.Setback setback ->
                Placeholders.message(setback.vehicle() ? text.vehicleSetback() : text.setback());
        };
    }

    private static List<Component> details(RecordedAlert.Mitigated mitigated, ReplayMitigationText text) {
        return switch (mitigated) {
            case RecordedAlert.Stopped stopped -> List.of(reason(stopped.cancellation(), text));
            case RecordedAlert.Setback setback when setback.vehicle() -> List.of();
            case RecordedAlert.Setback setback ->
                List.of(Placeholders.message(
                        text.blocks(), "blocks", String.format(Locale.ROOT, "%.2f", setback.blocks())));
        };
    }

    private static String action(Cancellation cancellation) {
        return switch (cancellation) {
            case Cancellation.Packet packet ->
                PlainText.words(packet.type().substring(packet.type().indexOf(':') + 1));
            case Cancellation.Action action -> PlainText.words(action.mitigation());
        };
    }

    private static Component reason(Cancellation cancellation, ReplayMitigationText text) {
        return switch (cancellation) {
            case Cancellation.Packet packet -> Placeholders.message(text.reason(), "reason", reason(packet.reason()));
            case Cancellation.Action action -> Placeholders.message(text.event(), "event", action.event());
        };
    }

    private static String reason(CancelReason reason) {
        return Arrays.stream(Limit.values())
                .filter(limit -> CancelReason.of(limit).equals(reason))
                .map(Limit::displayName)
                .findFirst()
                .orElseGet(() -> (reason.kind() + " " + PlainText.words(reason.by())).strip());
    }

    private ReplayText text() {
        return config.current().messages().command().replay();
    }
}
