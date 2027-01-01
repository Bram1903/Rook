/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.screen;

import ac.rook.core.replay.playback.alert.RecordedAlert;
import ac.rook.core.replay.viewer.ReplayViewer;
import ac.rook.core.replay.viewer.control.Control;
import ac.rook.plugin.replay.alert.RecordedAlertFormat;
import ac.rook.plugin.replay.file.ViewedReplay;
import ac.rook.plugin.replay.guest.Invitations;
import ac.rook.plugin.runtime.Services;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.gui.open.GuiRunner;
import ac.rook.plugin.staff.gui.replay.ReplayGuis;
import ac.rook.plugin.text.Placeholders;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.paper.PaperProtocol;
import org.bukkit.entity.Player;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class ReplayScreens {

    private static final Set<Control> FOR_GUESTS = EnumSet.of(Control.GUI, Control.LEAVE);

    private final Services rook;
    private final AlertViewers viewers;
    private final RecordedAlertFormat alerts;
    private final ReplayGuis guis;

    public ReplayScreens(Services rook, GuiRunner guis, AlertViewers viewers, Invitations invitations) {
        this.rook = rook;
        this.viewers = viewers;
        this.alerts = new RecordedAlertFormat(rook.config(), rook.registry());
        this.guis = new ReplayGuis(guis, rook.config(), viewers, alerts, invitations);
    }

    // on the viewer's thread
    public ReplayScreen of(Player viewer, ViewedReplay replay) {
        return new ReplayScreen(this, viewer, replay, new ReplayBar(rook, viewer, replay));
    }

    public Map<Control, Text> hotbar(boolean hosted) {
        Map<Control, Text> controls = new EnumMap<>(Control.class);
        rook.config().current().messages().command().replay().controls().forEach((control, name) -> {
            if (hosted || FOR_GUESTS.contains(control)) {
                controls.put(control, PaperProtocol.text(Placeholders.message(name)));
            }
        });
        return controls;
    }

    void alert(Player viewer, ViewedReplay replay, RecordedAlert alert) {
        boolean shows = switch (alert) {
            case RecordedAlert.Mitigated _ -> viewers.replayMitigations().on(viewer.getUniqueId());
            case RecordedAlert.Entry entry ->
                switch (entry.entry().type()) {
                    case EVENT -> replay.showsFlagsTo(viewer);
                    case CHAT -> showsChat(viewer, replay);
                    case FLAG, HIDDEN -> false;
                };
            case RecordedAlert.Chat _ -> showsChat(viewer, replay);
            case RecordedAlert.Flags _, RecordedAlert.Punishment _ -> replay.showsFlagsTo(viewer);
        };
        if (shows) {
            viewer.sendMessage(alerts.chat(alert));
        }
    }

    private boolean showsChat(Player viewer, ViewedReplay replay) {
        return replay.showsFlagsTo(viewer) && viewers.replayChat().on(viewer.getUniqueId());
    }

    void openGui(Player viewer, ReplayViewer watching, ViewedReplay replay) {
        guis.open(viewer, watching, replay);
    }
}
