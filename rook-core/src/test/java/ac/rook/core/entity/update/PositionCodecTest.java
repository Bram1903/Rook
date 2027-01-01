/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.update;

import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.DeltaStep;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PositionCodecTest {

    @Test
    void movesAnAxisFromTheRoundedBaseAndLeavesOneThatDoesNotMove() {
        PositionCodec codec = new PositionCodec();
        codec.setBase(0.1, 0.1, 0.1);
        EntityUpdate.Move move = codec.move(0.0, 1.0 / 4096.0, -1.0, null, 0, 0);
        assertThat(move.x()).isEqualTo(0.1);
        assertThat(move.y()).isEqualTo(411.0 / 4096.0);
        assertThat(move.z()).isEqualTo((410.0 - 4096.0) / 4096.0);
    }

    @Test
    void chainsTheStepsOfAPath() {
        PositionCodec codec = new PositionCodec();
        codec.setBase(0.1, 64.0, 0.0);
        SteppedPath path = codec.move(
                        List.of(
                                DeltaStep.of(Vector3d.of(1.0, 0.0, 0.0), 1),
                                DeltaStep.of(Vector3d.of(1.0, 0.0, 0.0), 2)),
                        false,
                        null,
                        0,
                        0)
                .path();
        assertThat(path.x(0)).isEqualTo(4506.0 / 4096.0);
        assertThat(path.x(1)).isEqualTo(8602.0 / 4096.0);
        assertThat(path.y(1)).isEqualTo(64.0);
        assertThat(path.ticks(1)).isEqualTo(2);
        assertThat(path.totalTicks()).isEqualTo(3);
    }

    @Test
    void countsTheNextMoveFromTheLast() {
        PositionCodec codec = new PositionCodec();
        codec.setBase(0.5, 64.0, 0.5);
        codec.move(1.0, 0.0, 0.0, null, 0, 0);
        assertThat(codec.move(0.5, 0.0, 0.0, null, 0, 0).x()).isEqualTo(2.0);
    }
}
