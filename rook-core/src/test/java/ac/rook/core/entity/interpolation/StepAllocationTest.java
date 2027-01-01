/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation;

import ac.rook.core.PlaySession;
import ac.rook.core.entity.interpolation.handler.InterpolationHandlers;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.SteppedPath;
import ac.rook.core.entity.update.UpdateTicks;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class StepAllocationTest {

    private static final int ROUNDS = 20;
    private static final int WARM_UP = 10;
    private static final int TICKS = 1_000;
    private static final com.sun.management.ThreadMXBean THREADS =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    private static final Rotation ROTATION = new Rotation(0.0F, 0.0F);
    private final PlaySession session = new PlaySession(Release.V26_4);

    @Test
    void stepsEveryHandlerInPlace() {
        assertThat(bytesATick(Release.V1_21_11, EntityType.ZOMBIE)).isZero();
        assertThat(bytesATick(Release.V26_3, EntityType.ZOMBIE)).isZero();
        assertThat(bytesATick(Release.V26_4, EntityType.PLAYER)).isZero();
    }

    private long bytesATick(Release release, EntityType type) {
        InterpolationHandlers handlers =
                new InterpolationHandlers(release.protocol(), HeadlessProtocol.data(release), _ -> TriState.FALSE);
        PossiblePosition start = new PossiblePosition(0.5, 64.0, 0.5);
        EntityInterpolation interpolation = new EntityInterpolation(
                handlers.create(type, start),
                (position, target) -> handlers.create(type, position, target),
                new EntityUpdates(0.5, 64.0, 0.5),
                new UpdateTicks(ping -> ping, _ -> true),
                session.player().ticks().rate(),
                EntityInterpolation.maxHandlers(release.protocol()),
                0);
        PossiblePosition position = new PossiblePosition();
        long[] rounds = new long[ROUNDS];
        for (int count = 0; count < ROUNDS * TICKS; count++) {
            double x = 0.5 + count / 8.0;
            interpolation.add(
                    release.protocol().isAtLeast(Release.V26_3)
                            ? new EntityUpdate.SteppedMove(
                                    new SteppedPath(new double[] {x, 64.0, 0.5}, new int[] {1}, false),
                                    ROTATION,
                                    count,
                                    count + 1)
                            : new EntityUpdate.Move(x, 64.0, 0.5, ROTATION, count, count + 1));
            long before = THREADS.getCurrentThreadAllocatedBytes();
            interpolation.advanceTo(count + 1);
            interpolation.position(position);
            long after = THREADS.getCurrentThreadAllocatedBytes();
            rounds[count / TICKS] += after - before;
        }
        assertThat(interpolation.handlers()).isEqualTo(1);
        long least = Arrays.stream(rounds).skip(WARM_UP).min().orElseThrow();
        System.out.println("A tick of a " + type + " on " + release + ": " + (double) least / TICKS + " bytes");
        return least;
    }
}
