/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack;

import ac.rook.core.player.action.attack.hit.EntityHit;
import ac.rook.core.ray.Ray;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HitFromInsideABlockTest {

    private static final double HALF_WIDTH = 0.3;

    // VoxelShape.clip puts the hit on the block 0.0045 blocks away
    @Test
    void aTargetCloserThanTheBlockAroundTheEyeIsHit() {
        assertThat(hit(0.002).nearest()).isLessThan(0.003);
    }

    @Test
    void aTargetBehindTheHitOnTheBlockIsNot() {
        assertThat(hit(0.02).nearest()).isEqualTo(Ray.NO_HIT);
    }

    private static EntityHit hit(double distance) {
        AttackSession session = new AttackSession(Release.V1_21_11);
        session.world().confirmed(() -> session.world().block(0, 65, 0, BlockType.COBWEB));
        session.standAt(0.5, 64.0, 0.5);
        session.addPlayer(AttackSession.TARGET, 0.5 + distance + HALF_WIDTH, 64.0, 0.5);
        session.moved(0.5, 64.0, 0.5, AttackSession.EAST);
        session.session().tickEnd();
        return session.attackLooking(AttackSession.EAST);
    }
}
