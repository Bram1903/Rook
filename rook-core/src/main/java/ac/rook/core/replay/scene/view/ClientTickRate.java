/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.view;

import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.replay.playback.PlaybackSpeed;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.ClientboundPlayerAbilities;
import ac.rook.protocol.packet.play.clientbound.world.state.TickingState;

import java.util.List;

// Minecraft.getTickTargetMillis never goes below 50 ms
public record ClientTickRate(PlaybackSpeed speed, boolean paused) {

    public static final ClientTickRate NORMAL = new ClientTickRate(PlaybackSpeed.NORMAL, false);

    private static final float FLYING_SPEED = 0.05F; // Abilities.DEFAULT_FLYING_SPEED
    private static final float WALKING_SPEED = 0.1F; // Abilities.DEFAULT_WALKING_SPEED

    public List<ClientboundPacket> packets(RookProtocol rookProtocol) {
        return List.of(tickingState(rookProtocol), abilities(rookProtocol));
    }

    private TickingState tickingState(RookProtocol rookProtocol) {
        TickingState state = rookProtocol.packet(Play.Clientbound.TICKING_STATE);
        state.tickRate(TickRate.TICKS_PER_SECOND * factor());
        state.frozen(paused);
        return state;
    }

    private ClientboundPlayerAbilities abilities(RookProtocol rookProtocol) {
        ClientboundPlayerAbilities abilities = rookProtocol.packet(Play.Clientbound.PLAYER_ABILITIES);
        abilities.invulnerable(true);
        abilities.canFly(true);
        abilities.flying(true);
        // a frozen client ticks its own player at 20 a second
        abilities.flyingSpeed(paused ? FLYING_SPEED : FLYING_SPEED / factor());
        abilities.walkingSpeed(WALKING_SPEED);
        return abilities;
    }

    private float factor() {
        return (float) Math.min(1.0, speed.factor());
    }
}
