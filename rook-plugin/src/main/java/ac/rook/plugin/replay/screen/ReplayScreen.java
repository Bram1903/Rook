/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.screen;

import ac.rook.core.replay.playback.alert.RecordedAlert;
import ac.rook.core.replay.viewer.ReplayViewer;
import ac.rook.plugin.replay.file.ViewedReplay;
import org.bukkit.entity.Player;

// what one viewer sees around the replay, on their thread unless noted
public final class ReplayScreen {

    private final ReplayScreens screens;
    private final Player viewer;
    private final ViewedReplay replay;
    private final ReplayBar bar;

    ReplayScreen(ReplayScreens screens, Player viewer, ViewedReplay replay, ReplayBar bar) {
        this.screens = screens;
        this.viewer = viewer;
        this.replay = replay;
        this.bar = bar;
    }

    public void show() {
        bar.show();
    }

    public void hide() {
        bar.hide();
        viewer.closeInventory();
    }

    public void openGui(ReplayViewer watching) {
        screens.openGui(viewer, watching, replay);
    }

    // on any thread
    public void alert(RecordedAlert alert) {
        screens.alert(viewer, replay, alert);
    }
}
