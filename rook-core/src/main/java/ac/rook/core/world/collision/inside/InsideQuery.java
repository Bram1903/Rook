/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.inside;

import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.FeetBlocks;
import ac.rook.core.world.collision.MovedBox;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockTags;
import ac.rook.protocol.world.block.BlockType;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

public final class InsideQuery {

    public static final double INSIDE_BLOCK = 1.0E-5F; // Entity.checkInsideBlocks
    private static final double MIN_SNOW = 0.9F; // PowderSnowBlock.getEntityInsideCollisionShape, after a fall
    private static final InsideBlocks.Kind[] KINDS = InsideBlocks.Kind.values();

    private final PacketWorld world;
    private final FeetBlocks.Cell powderSnowIn = this::powderSnowIn;
    private final BlockRange blocks = new BlockRange();
    private final BlockRange certainBlocks = new BlockRange();
    private final MutableBox passed = MutableBox.empty();
    private final MutableBox certainBox = MutableBox.empty();
    private Set<BlockType> fallResetting = Set.of();
    private @Nullable GameData readFrom;

    public InsideQuery(PacketWorld world) {
        this.world = world;
    }

    public void collect(MovedBox box, BlockCollision collision) {
        MutableBox now = box.now();
        InsideBlocks into = collision.inside();
        collision.previousInside().set(into);
        into.clear();
        passed.set(box.bounds()).deflate(INSIDE_BLOCK).inflate(SentPosition.THRESHOLD);
        if (!mayHoldAny()) {
            return;
        }
        if (BlockArea.tooLarge(passed)) {
            passUnknown(into);
            into.powderSnowAtFeet(TriState.UNKNOWN);
            return;
        }
        certainBox.set(box.smallestNow()).deflate(INSIDE_BLOCK + SentPosition.THRESHOLD);
        certainBlocks.set(certainBox);
        blocks.set(passed);
        while (blocks.next()) {
            pass(blocks.x(), blocks.y(), blocks.z(), into);
        }
        TriState atFeet = FeetBlocks.match(now.centerX(), now.minY(), now.centerZ(), box.error(), powderSnowIn);
        boolean inSnow = now.minY() - Math.floor(now.minY()) < MIN_SNOW - box.error();
        into.powderSnowAtFeet(inSnow ? atFeet : atFeet.and(TriState.UNKNOWN));
    }

    public void findPossible(MutableBox box, InsideBlocks into) {
        into.clear();
        passed.set(box);
        if (!mayHoldAny()) {
            return;
        }
        if (BlockArea.tooLarge(passed)) {
            passUnknown(into);
            into.powderSnowAtFeet(TriState.UNKNOWN);
            return;
        }
        certainBlocks.clear();
        blocks.set(passed);
        while (blocks.next()) {
            pass(blocks.x(), blocks.y(), blocks.z(), into);
        }
        into.powderSnowAtFeet(into.powderSnow());
    }

    // Entity.onInsideBlock, and Entity.move before 26.4: BlockTags.FALL_DAMAGE_RESETTING on the way of the feet
    public void findFallReset(MutableBox path, InsideBlocks into) {
        path.inflate(SentPosition.THRESHOLD);
        into.fallReset(BlockArea.tooLarge(path) ? TriState.UNKNOWN : resetsFall(path));
    }

    private TriState resetsFall(MutableBox path) {
        GameData data = world.data();
        if (data != readFrom) {
            readFrom = data;
            fallResetting = data.registry(Registries.BLOCK).tag(BlockTags.FALL_DAMAGE_RESETTING);
        }
        TriState found = TriState.FALSE;
        blocks.set(path);
        while (blocks.next() && !found.isTrue()) {
            found = found.or(world.block(blocks.x(), blocks.y(), blocks.z()).isOneOf(fallResetting));
        }
        return found;
    }

    private boolean mayHoldAny() {
        return world.query()
                .box(passed.minX(), passed.minY(), passed.minZ(), passed.maxX(), passed.maxY(), passed.maxZ())
                .containsAny(BlockKind.STUCK, BlockKind.STICKY)
                .result()
                .canBeTrue();
    }

    private void pass(int x, int y, int z, InsideBlocks into) {
        boolean certainly = certainBlocks.contains(x, y, z);
        switch (world.block(x, y, z)) {
            case PossibleBlock.Certain(BlockState state) -> pass(kind(state), certainly, into);
            case PossibleBlock.Either(BlockState first, BlockState second) -> {
                pass(kind(first), false, into);
                pass(kind(second), false, into);
            }
            case PossibleBlock.Unknown(List<BlockSummary> oneOf) -> {
                if (oneOf == null) {
                    passUnknown(into);
                    return;
                }
                for (int index = 0; index < oneOf.size(); index++) {
                    pass(kind(oneOf.get(index).anyState()), false, into);
                }
            }
        }
    }

    private static void passUnknown(InsideBlocks into) {
        for (InsideBlocks.Kind kind : KINDS) {
            into.passed(kind, false);
        }
    }

    private static void pass(InsideBlocks.@Nullable Kind kind, boolean certainly, InsideBlocks into) {
        if (kind != null) {
            into.passed(kind, certainly);
        }
    }

    private TriState powderSnowIn(int x, int y, int z) {
        return world.block(x, y, z).is(BlockType.POWDER_SNOW);
    }

    private static InsideBlocks.@Nullable Kind kind(BlockState state) {
        BlockType type = state.type();
        if (BlockType.COBWEB.equals(type)) {
            return InsideBlocks.Kind.COBWEB;
        }
        if (BlockType.SWEET_BERRY_BUSH.equals(type)) {
            return InsideBlocks.Kind.SWEET_BERRY_BUSH;
        }
        if (BlockType.POWDER_SNOW.equals(type)) {
            return InsideBlocks.Kind.POWDER_SNOW;
        }
        return BlockType.HONEY_BLOCK.equals(type) ? InsideBlocks.Kind.HONEY : null;
    }
}
