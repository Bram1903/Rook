/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.climb;

import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.collision.FeetBlocks;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.property.BlockProperty;
import lombok.Getter;

@Getter
final class Climbable {

    private final PacketWorld world;
    private final boolean glidesThroughVines;
    private final ClimbableTags tags = new ClimbableTags();
    private final FeetBlocks.Cell climbs = this::climbs;
    private final FeetBlocks.Cell climbsGliding = this::climbsGliding;
    private final FeetBlocks.Cell scaffolds = this::scaffolds;
    private TriState climbable = TriState.FALSE;
    private TriState climbableGliding = TriState.FALSE;
    private TriState scaffolding = TriState.FALSE;

    Climbable(PacketWorld world, Protocol protocol) {
        this.world = world;
        this.glidesThroughVines =
                protocol.isAtLeast(Release.V1_21_11); // LivingEntity.onClimbable, BlockTags.CAN_GLIDE_THROUGH
    }

    void update(double x, double y, double z) {
        tags.update(world);
        if (tags.knownByKind()
                && FeetBlocks.mayHold(world, x, y, z, BlockKind.CLIMBABLE).isFalse()) {
            climbable = TriState.FALSE;
            climbableGliding = TriState.FALSE;
            scaffolding = TriState.FALSE;
            return;
        }
        climbable = FeetBlocks.match(x, y, z, climbs);
        climbableGliding =
                glidesThroughVines && climbable.canBeTrue() ? FeetBlocks.match(x, y, z, climbsGliding) : climbable;
        scaffolding = FeetBlocks.match(x, y, z, scaffolds);
    }

    private TriState scaffolds(int x, int y, int z) {
        return world.block(x, y, z).is(BlockType.SCAFFOLDING);
    }

    private TriState climbs(int x, int y, int z) {
        PossibleBlock block = world.block(x, y, z);
        TriState tagged = block.isOneOf(tags.climbable());
        if (tagged.isTrue() || block.isOneOf(tags.trapdoors()).isFalse()) {
            return tagged;
        }
        return tagged.or(trapdoorOverLadder(x, y, z));
    }

    private TriState climbsGliding(int x, int y, int z) {
        TriState passedThrough = world.block(x, y, z).isOneOf(tags.glidedThrough());
        return climbs(x, y, z).and(passedThrough.not());
    }

    private TriState trapdoorOverLadder(int x, int y, int z) {
        return switch (world.block(x, y, z)) {
            case PossibleBlock.Certain(BlockState trapdoor) -> overLadder(trapdoor, x, y, z);
            case PossibleBlock.Either(BlockState first, BlockState second) ->
                TriState.oneOf(overLadder(first, x, y, z), overLadder(second, x, y, z));
            case PossibleBlock.Unknown _ -> TriState.UNKNOWN;
        };
    }

    private TriState overLadder(BlockState trapdoor, int x, int y, int z) {
        Direction facing = trapdoor.get(BlockProperty.FACING);
        if (!Boolean.TRUE.equals(trapdoor.get(BlockProperty.OPEN)) || facing == null) {
            return TriState.FALSE;
        }
        return world.block(x, y - 1, z)
                .matches(BlockType.LADDER, below -> facing.equals(below.get(BlockProperty.FACING)));
    }
}
