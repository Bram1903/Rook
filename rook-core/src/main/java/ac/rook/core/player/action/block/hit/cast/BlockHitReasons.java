/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.hit.cast;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.pick.rotation.UncertainPick;
import ac.rook.core.player.action.block.hit.BlockHitReason;
import ac.rook.core.ray.block.BlockOutline;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.jspecify.annotations.Nullable;

import java.util.Set;

public final class BlockHitReasons {

    private static final Set<BlockType> INTERACTION_SHAPES = Set.of( // BlockBehaviour.getInteractionShape
            BlockType.CAULDRON,
            BlockType.WATER_CAULDRON,
            BlockType.LAVA_CAULDRON,
            BlockType.POWDER_SNOW_CAULDRON,
            BlockType.COMPOSTER,
            BlockType.HOPPER,
            BlockType.SCAFFOLDING);

    private final RookPlayer player;
    private final UncertainPick pick;

    public BlockHitReasons(RookPlayer player) {
        this.player = player;
        this.pick = new UncertainPick(player);
    }

    public static boolean pistonMayPush(PacketWorld world, PossibleBlock block, int x, int y, int z) {
        return block instanceof PossibleBlock.Unknown
                && world.moving().pistonNear(x, y, z, x + 1.0, y + 1.0, z + 1.0).canBeTrue();
    }

    @Nullable
    public BlockHitReason sideUnknown(PossibleBlock block, int x, int y, int z) {
        if (block instanceof PossibleBlock.Unknown unknown && !unknown.outlineKnown()) {
            return BlockHitReason.BLOCK_NOT_CERTAIN;
        }
        if (BlockOutline.hasSidesOfFullBlock(block) || certainlyClosed(block, x, y, z)) {
            return null;
        }
        if (!BlockOutline.isKnown(block)) {
            return BlockHitReason.SHAPE_NOT_KNOWN;
        }
        if (block.isOneOf(INTERACTION_SHAPES).isFalse()) {
            return null;
        }
        return block instanceof PossibleBlock.Certain
                ? BlockHitReason.INTERACTION_SHAPE
                : BlockHitReason.BLOCK_NOT_CERTAIN;
    }

    private boolean certainlyClosed(PossibleBlock block, int x, int y, int z) {
        return block instanceof PossibleBlock.Certain(BlockState state)
                && player.world().moving().certainlyClosed(state, x, y, z);
    }

    @Nullable
    public BlockHitReason atPick() {
        if (pick.otherCamera()) {
            return BlockHitReason.CAMERA;
        }
        if (player.gameMode().is(GameMode.SPECTATOR).isTrue()) {
            return BlockHitReason.SPECTATOR;
        }
        return null;
    }

    @Nullable
    public BlockHitReason atLook() {
        if (!player.clientLoad().ticksPlayer()) {
            return BlockHitReason.LOADING;
        }
        if (pick.rotatedByVehicle()) {
            return BlockHitReason.ROTATED_BY_VEHICLE;
        }
        return pick.rotatedByServer() ? BlockHitReason.ROTATED_BY_SERVER : null;
    }

    @Nullable
    public BlockHitReason atDig() {
        BlockHitReason atPick = atPick();
        if (atPick != null) {
            return atPick;
        }
        if (player.inventory().selectedPierces().canBeTrue()) {
            return BlockHitReason.PIERCING_WEAPON;
        }
        return atLook();
    }
}
