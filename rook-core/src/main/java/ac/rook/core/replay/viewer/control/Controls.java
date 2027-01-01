/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.control;

import ac.rook.core.replay.playback.Replay;
import ac.rook.core.replay.viewer.control.click.ControlInput;
import ac.rook.protocol.packet.ServerboundPacket;

import java.time.Duration;

public final class Controls {

    private static final Duration JUMP = Duration.ofSeconds(5);

    private final ControlInput input = new ControlInput();
    private final Replay replay;
    private final Hotbar hotbar;
    private final Runnable openGui;
    private final Runnable leave;

    public Controls(Replay replay, Hotbar hotbar, Runnable openGui, Runnable leave) {
        this.replay = replay;
        this.hotbar = hotbar;
        this.openGui = openGui;
        this.leave = leave;
    }

    public void onPacket(ServerboundPacket packet) {
        input.clickOf(packet).filter(click -> hotbar.has(click.control())).ifPresent(click -> {
            if (click.right()) {
                right(click.control());
            } else {
                left(click.control());
            }
        });
    }

    private void right(Control control) {
        switch (control) {
            case GUI -> openGui.run();
            case BACK -> replay.seekBy(JUMP.negated());
            case PAUSE -> replay.togglePause();
            case FORWARD -> replay.seekBy(JUMP);
            case LEAVE -> leave.run();
        }
    }

    // a hit at nothing is easily made, so the others need a right click
    private void left(Control control) {
        switch (control) {
            case BACK -> replay.stepBack();
            case FORWARD -> replay.step();
            case GUI, PAUSE, LEAVE -> {}
        }
    }
}
