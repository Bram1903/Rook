/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.fluid.flow;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import lombok.Getter;

// EntityFluidInteraction.Tracker: what flows past a mover, known as long as every fluid it touches is
public final class FlowSum {

    private static final double MIN_LENGTH = 0.0032; // EntityFluidInteraction.Tracker.applyCurrentTo, 1.0E-5F squared

    private final Area sum = new Area().set(0.0, 0.0, 0.0);
    private final Area scaled = new Area();
    private final Span scale = new Span();
    private int count;

    @Getter
    private boolean known = true;

    void clear() {
        sum.set(0.0, 0.0, 0.0);
        count = 0;
        known = true;
    }

    void notKnown() {
        known = false;
    }

    // height is that of the fluids so far, which slows a flow below SHALLOW
    void add(FluidFlow flow, Span height) {
        scale.set(slowed(height.min()), slowed(height.max()));
        if (height.contains(FluidContact.SHALLOW)) {
            scale.include(FluidContact.SHALLOW);
        }
        scaled.x().set(flow.x()).multiply(scale.min(), scale.max());
        scaled.y().set(flow.y()).multiply(scale.min(), scale.max());
        scaled.z().set(flow.z()).multiply(scale.min(), scale.max());
        sum.add(scaled);
        count++;
    }

    private static double slowed(double height) {
        return height < FluidContact.SHALLOW ? height : 1.0;
    }

    // what pushes a player
    public Area average(Area into) {
        into.set(sum);
        double share = 1.0 / Math.max(count, 1);
        into.x().multiply(share);
        into.y().multiply(share);
        into.z().multiply(share);
        return into;
    }

    // what pushes anything else, as hard for the smallest flow
    public Area direction(Area into) {
        normalize(sum.x(), sum.y(), sum.z(), into.x());
        normalize(sum.y(), sum.x(), sum.z(), into.y());
        normalize(sum.z(), sum.x(), sum.y(), into.z());
        if (Math.hypot(Math.hypot(nearest(sum.x()), nearest(sum.y())), nearest(sum.z())) < MIN_LENGTH) {
            into.x().include(0.0);
            into.y().include(0.0);
            into.z().include(0.0);
        }
        return into;
    }

    private static void normalize(Span along, Span second, Span third, Span into) {
        double min = Math.hypot(nearest(second), nearest(third));
        double max = Math.hypot(farthest(second), farthest(third));
        into.set(
                FluidFlow.share(along.min(), along.min() < 0.0 ? min : max),
                FluidFlow.share(along.max(), along.max() > 0.0 ? min : max));
    }

    private static double nearest(Span axis) {
        return axis.distanceTo(0.0);
    }

    private static double farthest(Span axis) {
        return Math.max(Math.abs(axis.min()), Math.abs(axis.max()));
    }
}
