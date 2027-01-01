/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.fluid.flow;

import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import ac.rook.core.world.change.moving.Displacement;
import lombok.Getter;

@Getter
public final class FluidContact {

    public static final double SHALLOW = 0.4; // Entity.updateFluidHeightAndDoFluidPushing

    private final Span height = new Span(0.0);
    private final Span flowX = new Span().clear();
    private final Span flowY = new Span().clear();
    private final Span flowZ = new Span().clear();

    private final FlowSum flows = new FlowSum();

    private TriState touches = TriState.FALSE;
    private boolean shallow;

    public void clear() {
        touches = TriState.FALSE;
        flowX.clear();
        flowY.clear();
        flowZ.clear();
        flows.clear();
        shallow = false;
        height.set(0.0);
    }

    public void touch(double min, double max, boolean certainly) {
        if (max < 0.0) {
            return;
        }
        double minHeight = certainly ? Math.max(height.min(), min) : height.min();
        height.set(minHeight, Math.max(height.max(), max));
        touches = touches.isTrue() || certainly && min > 0.0 ? TriState.TRUE : TriState.UNKNOWN;
    }

    public void pushed(Displacement push) {
        boolean mayLeave = push.mayBeSideways() || push.y().max() > height.min();
        if (mayLeave && touches.canBeTrue()) {
            mayNotTouch();
        }
    }

    public void mayNotTouch() {
        touches = touches.and(TriState.UNKNOWN);
        flows.notKnown();
        height.set(0.0, height.max());
    }

    public void addFlow(FluidFlow flow, double minHeight, boolean certainly) {
        if (certainly) {
            flows.add(flow, height);
        } else {
            flows.notKnown();
        }
        flowX.include(flow.x());
        flowY.include(flow.y());
        flowZ.include(flow.z());
        shallow |= minHeight < SHALLOW;
    }

    public void addAnyFlow() {
        flows.notKnown();
        flowX.include(-1.0).include(1.0);
        flowY.include(-1.0).include(0.0);
        flowZ.include(-1.0).include(1.0);
        shallow = true;
    }

    public boolean mayFlow() {
        return flows(flowX) || flows(flowY) || flows(flowZ);
    }

    private static boolean flows(Span flow) {
        return !flow.isEmpty() && (flow.min() != 0.0 || flow.max() != 0.0);
    }
}
