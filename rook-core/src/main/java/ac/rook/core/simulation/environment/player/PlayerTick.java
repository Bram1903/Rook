/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.input.Keys;
import ac.rook.core.player.replica.status.flags.Flags;
import ac.rook.core.simulation.environment.modifier.ActiveEffects;
import ac.rook.core.simulation.environment.modifier.AttributeValues;
import ac.rook.core.simulation.environment.player.flight.PlayerFlight;
import ac.rook.core.simulation.environment.player.input.ItemUseSpeed;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.PossibleState;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.Attribute;

public final class PlayerTick {

    private static final float WATER_SLOW_DOWN = 0.8F; // LivingEntity.getWaterSlowDown before 26.4

    private final RookPlayer player;
    private final ActiveEffects activeEffects = new ActiveEffects();
    private final AttributeValues attributes;
    private final ItemUseSpeed itemUseSpeed;
    private final PlayerFlight playerFlight;
    private final boolean waterSlowsByDrag;

    public PlayerTick(RookPlayer player) {
        Protocol protocol = player.user().protocol();

        this.player = player;
        this.attributes = new AttributeValues(player.attributes()::value);
        this.itemUseSpeed = new ItemUseSpeed(player.inventory().usingItem(), protocol);
        this.playerFlight = new PlayerFlight(
                player.abilities(),
                player.flags(),
                player.fireworkRockets(),
                player.world(),
                player.ticks().rate());
        this.waterSlowsByDrag = protocol.isAtLeast(Release.V26_4);
    }

    public void applyTo(Tick tick) {
        applyKeys(tick);
        applyFlags(tick);
        tick.usingItem(player.inventory().usingItem().using());
        itemUseSpeed.applyTo(tick.itemUseSpeed());
        attributes.applyTo(tick.attributes());
        player.attributes().frost().applyTo(tick.attributes().movementSpeed());
        attributes.apply(Attribute.SNEAKING_SPEED, tick.attributes().sneakingSpeed());
        tick.attributes().noGravity(player.flags().noGravity().is(true));
        activeEffects.applyTo(tick, player.effects());
        tick.sprint().enoughFood(player.food().enoughToSprint());
        tick.fluid().waterSlowDown(waterSlowsByDrag ? tick.fluid().waterDrag() : WATER_SLOW_DOWN);
        tick.attackSlowed(player.trackers().attackStrength().slowed());
        tick.entitiesTicked(player.ticks().rate().regularSince(player.ticks().count() - 1));
        tick.spectator(player.playerInfos().spectator());
        playerFlight.applyTo(tick);
        if (tick.spectator().isTrue()) {
            tick.previous().onGround(false); // Player.tick
        }
    }

    private void applyKeys(Tick tick) {
        Keys keys = player.keys();
        tick.keys().clear();
        for (int index = 0; index < keys.possibleCount(); index++) {
            tick.keys().add(keys.possible(index));
        }
    }

    private void applyFlags(Tick tick) {
        Flags flags = player.flags();
        tick.sprint()
                .wasSprinting(tick.sprint().sprinting())
                .sprinting(flags.sprinting().is(true));
        tick.sprint()
                .modifier(PossibleState.of(player.attributes().sprintModifier()))
                .restarted(flags.sprintStartedAgain())
                .stoppedAgain(flags.sprintStoppedAgain());
    }
}
