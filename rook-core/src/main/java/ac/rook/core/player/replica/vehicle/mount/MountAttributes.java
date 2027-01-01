/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.status.attributes.Frost;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes.AttributeSnapshot;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.EntityType;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public final class MountAttributes {

    static final List<Attribute> TRACKED = List.of(
            Attribute.MOVEMENT_SPEED,
            Attribute.JUMP_STRENGTH,
            Attribute.STEP_HEIGHT,
            Attribute.GRAVITY,
            Attribute.FLYING_SPEED,
            Attribute.MOVEMENT_EFFICIENCY,
            Attribute.WATER_MOVEMENT_EFFICIENCY,
            Attribute.FRICTION_MODIFIER,
            Attribute.AIR_DRAG_MODIFIER,
            Attribute.BOUNCINESS);

    // Strider.SUFFOCATING_MODIFIER, which a client puts on and takes off itself in every tick
    private static final Identifier SUFFOCATING_MODIFIER = Identifier.withDefaultNamespace("suffocating");

    private static final Comparator<Double> ORDER = Comparator.naturalOrder();

    private static final Set<Attribute> ALL = Set.copyOf(TRACKED);

    private final GameData data;
    private final List<SplitState<Double>> values = new ArrayList<>(TRACKED.size());
    private final double[] newest = new double[TRACKED.size()];

    @Getter
    private final Frost frost;

    MountAttributes(Transactions transactions, GameData data, Protocol protocol, EntityType type) {
        this.data = data;

        for (int index = 0; index < newest.length; index++) {
            newest[index] = startingValue(type, TRACKED.get(index));
            values.add(transactions.splitState(newest[index]));
        }
        this.frost = new Frost(
                transactions,
                data,
                protocol,
                AttributeSnapshot.of(Attribute.MOVEMENT_SPEED, startingValue(type, Attribute.MOVEMENT_SPEED)));
    }

    public double min(Attribute attribute) {
        return value(attribute).min(ORDER);
    }

    public double max(Attribute attribute) {
        return value(attribute).max(ORDER);
    }

    public SplitState<Double> value(Attribute attribute) {
        int index = TRACKED.indexOf(attribute);
        if (index < 0) {
            throw new IllegalArgumentException("Not a tracked attribute of a mount: " + attribute);
        }
        return values.get(index);
    }

    void update(UpdateAttributes packet) {
        for (AttributeSnapshot sent : packet.attributes(ALL)) {
            AttributeSnapshot snapshot = sent.without(SUFFOCATING_MODIFIER);
            int index = TRACKED.indexOf(snapshot.attribute());
            // AttributeMap.getInstance is null for what the type does not have, and a client leaves it out
            boolean has = index >= 0 && !Double.isNaN(newest[index]);
            if (has && Attribute.MOVEMENT_SPEED.equals(snapshot.attribute())) {
                frost.updateSpeed(snapshot);
            }
            Double value = has ? data.attributeRanges().value(snapshot) : null;
            if (value != null && Double.compare(value, newest[index]) != 0) {
                newest[index] = value;
                values.get(index).set(value);
            }
        }
    }

    private double startingValue(EntityType type, Attribute attribute) {
        Double base = data.defaultAttributes().value(type, attribute);
        Double value = base == null ? null : data.attributeRanges().value(AttributeSnapshot.of(attribute, base));
        return value == null ? Double.NaN : value;
    }
}
