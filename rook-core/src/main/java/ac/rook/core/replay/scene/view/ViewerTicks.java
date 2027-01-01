/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.view;

import ac.rook.core.replay.playback.PlaybackClock;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.state.TickingStep;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class ViewerTicks {

    private final RookProtocol rookProtocol;
    private @Nullable ClientTickRate sentRate;
    private int sentSteps;

    public ViewerTicks(RookProtocol rookProtocol) {
        this.rookProtocol = rookProtocol;
    }

    public List<ClientboundPacket> follow(PlaybackClock clock) {
        List<ClientboundPacket> packets = new ArrayList<>();
        ClientTickRate rate = new ClientTickRate(clock.speed(), clock.paused());
        if (!rate.equals(sentRate)) {
            packets.addAll(rate.packets(rookProtocol));
            sentRate = rate;
        }
        if (clock.steps() != sentSteps) {
            packets.add(step(clock.steps() - sentSteps));
            sentSteps = clock.steps();
        }
        return packets;
    }

    public void newScene() {
        sentRate = null;
    }

    private TickingStep step(int ticks) {
        TickingStep step = rookProtocol.packet(Play.Clientbound.TICKING_STEP);
        step.tickSteps(ticks);
        return step;
    }
}
