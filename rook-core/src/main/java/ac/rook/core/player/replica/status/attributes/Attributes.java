/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.attributes;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.world.entity.Attribute;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Attributes {

    private static final Comparator<Double> ORDER = Comparator.naturalOrder();

    private final List<SplitState<Double>> values = new ArrayList<>(TrackedAttributes.TRACKED.size());

    @Getter
    private final SplitState<TriState> sprintModifier;

    @Getter
    private final AppliedScale appliedScale;

    @Getter
    private final Frost frost;

    // a new LocalPlayer has the default of each
    public Attributes(Transactions transactions, GameData data, Protocol protocol) {
        for (int index = 0; index < TrackedAttributes.TRACKED.size(); index++) {
            double base = TrackedAttributes.defaultBase(data, index);
            values.add(transactions.splitState(TrackedAttributes.value(data, index, base)));
        }
        this.sprintModifier = transactions.splitState(TriState.FALSE);
        this.appliedScale = new AppliedScale(scale());
        this.frost = new Frost(transactions, data, protocol, TrackedAttributes.defaultSpeed(data));
    }

    public double min(Attribute attribute) {
        return value(attribute).min(ORDER);
    }

    public double max(Attribute attribute) {
        return value(attribute).max(ORDER);
    }

    public double confirmed(Attribute attribute) {
        return value(attribute).confirmed();
    }

    public SplitState<Double> scale() {
        return value(Attribute.SCALE);
    }

    public SplitState<Double> value(Attribute attribute) {
        int index = TrackedAttributes.index(attribute);
        if (index < 0) {
            throw new IllegalArgumentException("Not a tracked attribute: " + attribute);
        }
        return values.get(index);
    }

    SplitState<Double> value(int index) {
        return values.get(index);
    }
}
