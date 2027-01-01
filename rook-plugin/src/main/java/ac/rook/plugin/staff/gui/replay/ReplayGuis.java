/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.replay;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.replay.viewer.ReplayViewer;
import ac.rook.plugin.replay.alert.RecordedAlertFormat;
import ac.rook.plugin.replay.file.ViewedReplay;
import ac.rook.plugin.replay.guest.Invitations;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.gui.open.GuiRunner;
import ac.rook.plugin.staff.gui.replay.status.ReplayStatusGui;
import ac.rook.plugin.staff.gui.view.Click;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

public final class ReplayGuis {

    private final GuiRunner runner;
    private final ConfigHolder config;
    private final AlertViewers viewers;

    @Getter(AccessLevel.PACKAGE)
    private final RecordedAlertFormat alerts;

    private final Invitations invitations;

    public ReplayGuis(
            GuiRunner runner,
            ConfigHolder config,
            AlertViewers viewers,
            RecordedAlertFormat alerts,
            Invitations invitations) {
        this.runner = runner;
        this.config = config;
        this.viewers = viewers;
        this.alerts = alerts;
        this.invitations = invitations;
    }

    // on the viewer's thread
    public void open(Player viewer, ReplayViewer watching, ViewedReplay replay) {
        runner.open(viewer, new ReplayOptionsGui(this, watching, viewers, replay));
    }

    FlagsGui flags(ReplayViewer watching) {
        return new FlagsGui(watching, alerts);
    }

    InviteGui invite(Player host) {
        return new InviteGui(invitations, host);
    }

    ReplayStatusGui status(ViewedReplay replay) {
        return new ReplayStatusGui(replay.replay(), config, replay.player());
    }

    // the GUI would cover what changes
    static Consumer<Click> closed(Runnable use) {
        return click -> {
            click.close();
            use.run();
        };
    }
}
