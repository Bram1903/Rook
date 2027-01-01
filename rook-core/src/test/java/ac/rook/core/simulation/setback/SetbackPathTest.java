/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback;

import ac.rook.protocol.geometry.vector.Vector3d;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SetbackPathTest {

    private static final Vector3d MOTION = Vector3d.of(0.3, 0.2, 0.0);

    private final SetbackPosition first = new SetbackPosition(Vector3d.of(1.0, 65.0, 0.0), 0.0, 0.0);
    private final SetbackPosition last = new SetbackPosition(Vector3d.of(2.0, 64.0, 0.0), 1.0, 1.0).withMotion(MOTION);
    private final SetbackPath path = new SetbackPath(Vector3d.of(0.0, 64.0, 0.0), List.of(first, last));

    @Test
    void theLastPlaceKeepsItsMotionWhereAllOfThemMove() {
        SetbackPath moved = path.moved(place -> Vector3d.of(place.x() + 5.0, place.y(), place.z()));

        assertThat(moved.end()).isEqualTo(Vector3d.of(7.0, 64.0, 0.0));
        assertThat(moved.positions().getLast().motion()).isEqualTo(MOTION);
    }

    @Test
    void theLastPlaceAloneKeepsItsMotion() {
        assertThat(path.toEnd().positions().getLast().motion()).isEqualTo(MOTION);
    }
}
