/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation;

import lombok.Getter;

import java.time.Duration;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Optional;

// a strength is the factor what the type acts on is scaled by, so the strongest is the lowest and 0 cancels
@Getter
public enum Mitigation {
    ATTACK_CANCELLED(MitigationType.ATTACK, 0.0, 0),
    ATTACK_SHORT(MitigationType.ATTACK, 0.0, 200),
    ATTACK_DAMAGE_SHORT(MitigationType.ATTACK_DAMAGE, 0.75, 1_000),
    ATTACK_DAMAGE_SHORT_STRONG(MitigationType.ATTACK_DAMAGE, 0.5, 1_000),
    ATTACK_DAMAGE_HALVED(MitigationType.ATTACK_DAMAGE, 0.5, 2_000),
    ATTACK_DAMAGE_HALVED_LONG(MitigationType.ATTACK_DAMAGE, 0.5, 5_000),
    ATTACK_DAMAGE_LONG(MitigationType.ATTACK_DAMAGE, 0.75, 15_000),
    ATTACK_DAMAGE_LONG_STRONG(MitigationType.ATTACK_DAMAGE, 0.6, 60_000),
    ATTACK_REACH_LONG(MitigationType.ATTACK_REACH, 0.93, 60_000), // 2.8 of 3 blocks
    DEFENSE_LONG(MitigationType.DEFENSE, 0.8, 15_000), // the damage of a hit is divided by it
    DEFENSE_LONG_STRONG(MitigationType.DEFENSE, 0.75, 60_000),
    SHIELD_LONG(MitigationType.SHIELD, 0.0, 60_000),
    INTERACT_SHORT(MitigationType.INTERACT, 0.0, 200),
    INTERACT_LONG(MitigationType.INTERACT, 0.0, 2_000),
    INTERACT_LONGEST(MitigationType.INTERACT, 0.0, 5_000),
    ITEM_USE_SHORT(MitigationType.ITEM_USE, 0.0, 200),
    ITEM_USE_LONG(MitigationType.ITEM_USE, 0.0, 2_000),
    ITEM_USE_LONGEST(MitigationType.ITEM_USE, 0.0, 5_000),
    SLOT_SHORT(MitigationType.SLOT, 0.0, 200),
    SLOT_LONG(MitigationType.SLOT, 0.0, 2_000),
    SLOT_LONGEST(MitigationType.SLOT, 0.0, 5_000),
    SPRINT_CANCELLED(MitigationType.SPRINT, 0.0, 200), // until the server has read the flagged start
    SPRINT_SHORT(MitigationType.SPRINT, 0.0, 1_000),
    SPRINT_LONG(MitigationType.SPRINT, 0.0, 5_000),
    REGENERATION_SHORT(MitigationType.REGENERATION, 0.0, 5_000),
    REGENERATION_LONG(MitigationType.REGENERATION, 0.0, 15_000),
    INVENTORY_CLICK_SHORT(MitigationType.INVENTORY_CLICK, 0.0, 75),
    INVENTORY_CLICK_LONG(MitigationType.INVENTORY_CLICK, 0.0, 1_000),
    INVENTORY_CLICK_LONGER(MitigationType.INVENTORY_CLICK, 0.0, 2_000),
    INVENTORY_CLICK_LONGEST(MitigationType.INVENTORY_CLICK, 0.0, 5_000),
    BLOCK_BREAK_SHORT(MitigationType.BLOCK_BREAK, 0.0, 200),
    BLOCK_BREAK_LONG(MitigationType.BLOCK_BREAK, 0.0, 2_000),
    BLOCK_BREAK_LONGEST(MitigationType.BLOCK_BREAK, 0.0, 5_000),
    BLOCK_PLACE_SHORT(MitigationType.BLOCK_PLACE, 0.0, 200),
    BLOCK_PLACE_LONG(MitigationType.BLOCK_PLACE, 0.0, 2_000),
    BLOCK_PLACE_LONGEST(MitigationType.BLOCK_PLACE, 0.0, 5_000),
    GLIDE_SHORT(MitigationType.GLIDE, 0.0, 200),
    GLIDE_LONG(MitigationType.GLIDE, 0.0, 2_000),
    GLIDE_LONGEST(MitigationType.GLIDE, 0.0, 5_000),
    RIDE_CANCELLED(MitigationType.RIDE, 0.0, 0),
    RIDE_SHORT(MitigationType.RIDE, 0.0, 5_000),
    RIDE_LONG(MitigationType.RIDE, 0.0, 15_000),
    TICK_CANCELLED(MitigationType.TICK, 0.0, 0),
    TICK_SHORT(MitigationType.TICK, 0.0, 1_000),
    TICK_LONG(MitigationType.TICK, 0.0, 5_000),
    MOVE_CANCELLED(MitigationType.MOVE, 0.0, 0),
    SETBACK(MitigationType.SETBACK, 0.0, 0),
    GROUND_CLEARED(MitigationType.GROUND, 0.0, 0),
    PACKET_CANCELLED(MitigationType.PACKET, 0.0, 0);

    private static final int MIN_LASTING_MILLIS = 1_000;

    private final MitigationType type;
    private final double strength;
    private final int millis;
    private final Duration duration;

    Mitigation(MitigationType type, double strength, int millis) {
        this.type = type;
        this.strength = strength;
        this.millis = millis;
        this.duration = Duration.ofMillis(millis);
    }

    public boolean lasting() {
        return millis >= MIN_LASTING_MILLIS;
    }

    public Optional<Mitigation> withoutLasting() {
        if (!lasting()) {
            return Optional.of(this);
        }
        return Arrays.stream(values())
                .filter(mitigation -> mitigation.type == type && !mitigation.lasting())
                .max(Comparator.comparingInt(Mitigation::millis));
    }
}
