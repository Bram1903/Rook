/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.view;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.hud.HudScene;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.packet.ClientboundPacket;
import lombok.Getter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

// the recorded HUD while the viewer has it switched on, on the replay's thread unless noted
public final class HudView {

    private final HudScene scene;
    private final List<ClientboundPacket> changes = new ArrayList<>();

    // on any thread
    @Getter
    private volatile boolean on;

    private boolean shown;

    HudView(SceneContext context) {
        this.scene = new HudScene(context);
    }

    // on any thread, and returns whether it is on
    public synchronized boolean toggle() {
        on = !on;
        return on;
    }

    void onPacket(RecordedPacket packet, RecordedWorld world) {
        if (shown) {
            scene.of(packet, world).ifPresent(changes::add);
        }
    }

    void update(RecordedWorld world, SceneOutput output) throws IOException {
        if (on != shown) {
            shown = !shown;
            changes.clear();
            if (shown) {
                output.showHud(scene.of(world));
            } else {
                output.hideHud();
            }
        } else if (!changes.isEmpty()) {
            output.changeHud(List.copyOf(changes));
            changes.clear();
        }
    }

    // after a jump or a new scene, for which no packet of the HUD is played
    void renew(RecordedWorld world, SceneOutput output) throws IOException {
        if (shown) {
            changes.clear();
            output.showHud(scene.of(world));
        }
    }
}
