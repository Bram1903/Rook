/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.attributes;

import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes.AttributeSnapshot;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.EntityType;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

// the attributes of the player a check or the engine reads, each at its index, and what a new LocalPlayer has of each
final class TrackedAttributes {

    static final List<Attribute> TRACKED = List.of(
            Attribute.ENTITY_INTERACTION_RANGE,
            Attribute.BLOCK_INTERACTION_RANGE,
            Attribute.SCALE,
            Attribute.MOVEMENT_SPEED,
            Attribute.GRAVITY,
            Attribute.STEP_HEIGHT,
            Attribute.JUMP_STRENGTH,
            Attribute.SNEAKING_SPEED,
            Attribute.MOVEMENT_EFFICIENCY,
            Attribute.WATER_MOVEMENT_EFFICIENCY,
            Attribute.SAFE_FALL_DISTANCE,
            Attribute.FALL_DAMAGE_MULTIPLIER,
            Attribute.BLOCK_BREAK_SPEED,
            Attribute.MINING_EFFICIENCY,
            Attribute.SUBMERGED_MINING_SPEED,
            Attribute.FRICTION_MODIFIER,
            Attribute.AIR_DRAG_MODIFIER,
            Attribute.BOUNCINESS,
            Attribute.ATTACK_SPEED);

    private static final double NO_FRICTION_MODIFIER = 1.0; // Attributes.FRICTION_MODIFIER, from 26.2
    private static final double NO_AIR_DRAG_MODIFIER = 1.0; // Attributes.AIR_DRAG_MODIFIER, from 26.2
    private static final double NO_BOUNCINESS = 0.0; // Attributes.BOUNCINESS, from 26.2
    private static final Map<Attribute, Double> BEFORE_ADDED = Map.of(
            Attribute.FRICTION_MODIFIER, NO_FRICTION_MODIFIER,
            Attribute.AIR_DRAG_MODIFIER, NO_AIR_DRAG_MODIFIER,
            Attribute.BOUNCINESS, NO_BOUNCINESS);

    private static final Map<Attribute, Integer> INDEXES = IntStream.range(0, TRACKED.size())
            .boxed()
            .collect(Collectors.toUnmodifiableMap(TRACKED::get, index -> index));

    private TrackedAttributes() {}

    static Set<Attribute> all() {
        return INDEXES.keySet();
    }

    static int index(Attribute attribute) {
        return INDEXES.getOrDefault(attribute, -1);
    }

    static double value(GameData data, int index, double base) {
        Double value = data.attributeRanges().value(AttributeSnapshot.of(TRACKED.get(index), base));
        return value != null ? value : Objects.requireNonNull(BEFORE_ADDED.get(TRACKED.get(index)));
    }

    static AttributeSnapshot defaultSpeed(GameData data) {
        return AttributeSnapshot.of(Attribute.MOVEMENT_SPEED, defaultBase(data, INDEXES.get(Attribute.MOVEMENT_SPEED)));
    }

    static double defaultBase(GameData data, int index) {
        Double base = data.defaultAttributes().value(EntityType.PLAYER, TRACKED.get(index));
        return base != null ? base : Objects.requireNonNull(BEFORE_ADDED.get(TRACKED.get(index)));
    }
}
