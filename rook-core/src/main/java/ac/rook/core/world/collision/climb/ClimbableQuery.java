/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.climb;

import ac.rook.core.math.MutableBox;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.release.Protocol;

public final class ClimbableQuery {

    private final PacketWorld world;
    private final Climbable climbable;

    public ClimbableQuery(PacketWorld world, Protocol protocol) {
        this.world = world;
        this.climbable = new Climbable(world, protocol);
    }

    public void collect(MutableBox last, MutableBox now, BlockCollision into) {
        climbable.update(now.centerX(), now.minY(), now.centerZ());
        into.climbable().after(climbable.climbable());
        climbable.update(last.centerX(), last.minY(), last.centerZ());
        into.climbable()
                .before(climbable.climbable())
                .beforeGliding(climbable.climbableGliding())
                .scaffolding(climbable.scaffolding());
        if (into.climbable().before().canBeTrue() && !climbableOnServer(last)) {
            world.predictions().ghostBlocks().climb(last.centerX(), last.minY(), last.centerZ());
        }
    }

    public boolean mayHold(MutableBox box) {
        return world.query()
                .box(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())
                .containsAny(BlockKind.CLIMBABLE)
                .result()
                .canBeTrue();
    }

    private boolean climbableOnServer(MutableBox box) {
        return world.serverMayHave(
                BlockKind.CLIMBABLE,
                BlockPosition.floor(box.centerX()),
                BlockPosition.floor(box.minY()),
                BlockPosition.floor(box.centerZ()));
    }
}
