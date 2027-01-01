/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.abilities;

import ac.rook.core.entity.info.PlayerInfos;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.player.ClientboundPlayerAbilities;
import ac.rook.protocol.world.entity.player.mode.GameMode;

public final class AbilitiesTracker {

    private final Abilities abilities;
    private final PlayerInfos playerInfos;
    private final SplitState<Boolean> flying;
    private final SplitState<Boolean> mayFly;
    private final SplitState<Float> walkingSpeed;
    private final SplitState<Float> flyingSpeed;

    public AbilitiesTracker(Abilities abilities, PlayerInfos playerInfos) {
        this.abilities = abilities;
        this.playerInfos = playerInfos;
        this.flying = abilities.flying();
        this.mayFly = abilities.mayFly();
        this.walkingSpeed = abilities.walkingSpeed();
        this.flyingSpeed = abilities.flyingSpeed();
    }

    public void playerAbilities(ClientboundPlayerAbilities packet, AfterContext context) {
        if (!context.cancelled()) {
            setFlying(packet.flying(), packet.canFly());
            abilities.instabuild().set(packet.instabuild());
            walkingSpeed.set(packet.walkingSpeed());
            setFlyingSpeed(packet.flyingSpeed());
        }
    }

    // the client keeps the speed it scrolled to when it is no spectator anymore
    public void playerInfoUpdate() {
        if (playerInfos.newestSpectator() && !abilities.flyingSpeedScrolled().newest()) {
            abilities.flyingSpeedScrolled().set(true);
        }
    }

    public void onUpdateAbilities(ac.rook.protocol.packet.play.serverbound.player.ServerboundPlayerAbilities packet) {
        TriState allowed = packet.flying() ? mayFly.is(true) : TriState.TRUE;
        TriState repeated = flying.is(packet.flying());
        abilities.flyingRepeated(repeated);
        abilities.flyingAllowed(allowed);
        if (!allowed.canBeTrue()) {
            return;
        }
        flying.setByClient(packet.flying());
        if (repeated.isTrue()) {
            return;
        }
        if (packet.flying()) {
            abilities.startedFlyingThisTick(true);
        } else {
            abilities.stoppedFlyingThisTick(true);
        }
    }

    public void tickEnd() {
        abilities.startedFlyingThisTick(false);
        abilities.stoppedFlyingThisTick(false);
    }

    public void newPlayer(GameMode mode) {
        setFlying(mode.equals(GameMode.SPECTATOR), mayFly(mode));
        abilities.instabuild().set(mode.equals(GameMode.CREATIVE));
        walkingSpeed.set(Abilities.DEFAULT_WALKING_SPEED);
        setFlyingSpeed(Abilities.DEFAULT_FLYING_SPEED);
    }

    public void updatePlayerAbilities(GameMode mode) {
        abilities.instabuild().set(mode.equals(GameMode.CREATIVE));
        if (mode.equals(GameMode.CREATIVE)) {
            mayFly.set(true);
        } else {
            setFlying(mode.equals(GameMode.SPECTATOR), mayFly(mode));
        }
    }

    // LocalPlayer.aiStep starts to fly only where the player may
    private void setFlying(boolean flying, boolean mayFly) {
        this.mayFly.set(mayFly);
        if (mayFly) {
            this.flying.set(flying);
        } else {
            this.flying.replace(flying);
        }
    }

    private void setFlyingSpeed(float speed) {
        flyingSpeed.set(speed);
        abilities.flyingSpeedScrolled().set(playerInfos.newestSpectator());
    }

    private static boolean mayFly(GameMode mode) {
        return mode.equals(GameMode.CREATIVE) || mode.equals(GameMode.SPECTATOR);
    }
}
