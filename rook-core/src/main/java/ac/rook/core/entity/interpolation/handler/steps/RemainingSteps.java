/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.handler.steps;

import ac.rook.core.entity.interpolation.handler.target.PositionDelta;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.PossiblePosition;
import lombok.Getter;

public final class RemainingSteps {

    private static final int FIRST_LENGTH = 4;

    private PossiblePosition[] positions;
    private float[] weights;
    private int first;

    @Getter
    private int size;

    public RemainingSteps() {
        this(FIRST_LENGTH);
    }

    private RemainingSteps(int length) {
        this.positions = boxes(length);
        this.weights = new float[length];
    }

    private RemainingSteps(RemainingSteps other) {
        this(other.positions.length);
        for (int step = 0; step < other.size; step++) {
            add(other.position(step), other.weight(step));
        }
    }

    public void add(double x, double y, double z, float weight) {
        slot().set(x, y, z);
        weights[index(size++)] = weight;
    }

    private PossiblePosition slot() {
        if (size == positions.length) {
            grow();
        }
        return positions[index(size)];
    }

    private void grow() {
        PossiblePosition[] grownPositions = boxes(positions.length * 2);
        float[] grownWeights = new float[weights.length * 2];
        for (int step = 0; step < size; step++) {
            grownPositions[step].set(position(step));
            grownWeights[step] = weight(step);
        }
        positions = grownPositions;
        weights = grownWeights;
        first = 0;
    }

    private int index(int step) {
        return (first + step) % positions.length;
    }

    public void add(PossiblePosition position, float weight) {
        slot().set(position);
        weights[index(size++)] = weight;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public PossiblePosition firstPosition() {
        return positions[first];
    }

    public float firstWeight() {
        return weights[first];
    }

    public void firstWeight(float weight) {
        weights[first] = weight;
    }

    public void removeFirst() {
        first = index(1);
        size--;
    }

    public void clear() {
        first = 0;
        size = 0;
    }

    public void includeInto(PossiblePosition box) {
        for (int step = 0; step < size; step++) {
            box.include(position(step));
        }
    }

    public void addDelta(PositionDelta delta) {
        for (int step = 0; step < size; step++) {
            delta.addTo(position(step));
        }
    }

    public boolean sameAs(RemainingSteps other) {
        if (size != other.size) {
            return false;
        }
        for (int step = 0; step < size; step++) {
            if (!position(step).sameAs(other.position(step)) || Float.compare(weight(step), other.weight(step)) != 0) {
                return false;
            }
        }
        return true;
    }

    public boolean end(PossiblePosition into) {
        int lastWeighed = size - 1;
        while (lastWeighed >= 0 && weight(lastWeighed) <= 0.0F) {
            lastWeighed--;
        }
        if (lastWeighed < 0) {
            return false;
        }
        into.set(position(lastWeighed));
        for (int step = lastWeighed + 1; step < size; step++) {
            into.include(position(step));
        }
        into.inflate(EntityUpdate.MinecartSteps.PARTIAL_TICK_ROUNDING);
        return true;
    }

    public RemainingSteps copy() {
        return new RemainingSteps(this);
    }

    public PossiblePosition position(int step) {
        return positions[index(step)];
    }

    public float weight(int step) {
        return weights[index(step)];
    }

    private static PossiblePosition[] boxes(int length) {
        PossiblePosition[] boxes = new PossiblePosition[length];
        for (int index = 0; index < length; index++) {
            boxes[index] = new PossiblePosition();
        }
        return boxes;
    }
}
