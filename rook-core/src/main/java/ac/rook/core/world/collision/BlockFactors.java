/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision;

import ac.rook.core.math.MutableBox;
import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.collision.support.BlocksBelow;
import ac.rook.core.world.collision.support.SupportingBlocks;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.List;
import java.util.function.Consumer;

@Getter
public final class BlockFactors {

    public static final float DEFAULT_FRICTION = 0.6F; // BlockBehaviour.Properties.friction
    private static final float MIN_SLIPPERY = 0.8F; // Blocks.SLIME_BLOCK
    public static final float MAX_FRICTION = 0.989F; // Blocks.BLUE_ICE
    private static final float MIN_SPEED_FACTOR = 0.4F; // Blocks.SOUL_SAND
    private static final float MIN_JUMP_FACTOR = 0.5F; // Blocks.HONEY_BLOCK
    private static final double AFFECTS_MOVEMENT = 0.500001F; // Entity.getBlockPosBelowThatAffectsMyMovement
    static final double LANDED_ON = 0.2F; // Entity.getOnPosLegacy
    private static final float SLIME_BOUNCE = 1.0F; // SlimeBlock.bounceUp before 26.2
    private static final float BED_BOUNCE = 0.66F; // BedBlock.bounceUp before 26.2
    private static final float MAX_BOUNCE = 1.0F; // Blocks.SLIME_BLOCK

    @Getter(AccessLevel.NONE)
    private final boolean restitutesMovement;

    private final Span friction = new Span();
    private final Span minFriction = new Span();
    private final Span slipperyFriction = new Span();
    private final Span speedFactor = new Span();
    private final Span jumpFactor = new Span();
    private final Span bounce = new Span();

    @Getter(AccessLevel.NONE)
    private final Consumer<PossibleBlock> affecting = block -> include(block, this::includeAffecting);

    @Getter(AccessLevel.NONE)
    private final Consumer<PossibleBlock> landedOn = block -> include(block, this::includeLandedOn);

    @Getter(AccessLevel.NONE)
    private final Consumer<PossibleBlock> atFeet = block -> include(block, this::includeFeet);

    @Getter(AccessLevel.NONE)
    private final BounceTag bounceTag = new BounceTag();

    @Getter(AccessLevel.NONE)
    private boolean maySlime;

    @Getter(AccessLevel.NONE)
    private boolean mayNotSlime;

    @Getter(AccessLevel.NONE)
    private boolean maySuppressBounce;

    @Getter(AccessLevel.NONE)
    private boolean mayNotSuppressBounce;

    @Getter(AccessLevel.NONE)
    private boolean speedOfBelow;

    @Getter(AccessLevel.NONE)
    private boolean jumpOfBelow;

    BlockFactors(Protocol protocol) {
        this.restitutesMovement = protocol.isAtLeast(Release.V26_2);
    }

    void clear() {
        friction.set(DEFAULT_FRICTION);
        minFriction.set(DEFAULT_FRICTION);
        slipperyFriction.clear();
        speedFactor.set(1.0);
        jumpFactor.set(1.0);
        bounce.set(0.0);
        maySlime = false;
        mayNotSlime = true;
        maySuppressBounce = false;
        mayNotSuppressBounce = true;
    }

    void update(BlocksBelow below, SupportingBlocks support, MutableBox at) {
        friction.clear();
        minFriction.clear();
        slipperyFriction.clear();
        speedFactor.clear();
        jumpFactor.clear();
        bounce.clear();
        maySlime = false;
        mayNotSlime = false;
        maySuppressBounce = false;
        mayNotSuppressBounce = false;
        speedOfBelow = false;
        jumpOfBelow = false;
        if (BlocksBelow.tooLarge(support, at)) {
            includeAnyBlock();
            return;
        }
        for (int y = BlockPosition.floor(at.minY()); y <= BlockPosition.floor(at.maxY()); y++) {
            below.forEach(at, y, atFeet);
        }
        below.forEach(support, at, AFFECTS_MOVEMENT, affecting);
        below.forEach(support, at, LANDED_ON, landedOn);
    }

    // a teleport may put the feet elsewhere than what the entity still stands on
    boolean mayApply(PacketWorld world, MutableBox supported, MutableBox at) {
        bounceTag.update(world);
        return !bounceTag.knownByKind()
                || world.query()
                        .box(
                                Math.min(supported.minX(), at.minX()),
                                at.minY() - AFFECTS_MOVEMENT,
                                Math.min(supported.minZ(), at.minZ()),
                                Math.max(supported.maxX(), at.maxX()),
                                at.maxY(),
                                Math.max(supported.maxZ(), at.maxZ()))
                        .containsAny(BlockKind.FACTOR)
                        .result()
                        .canBeTrue();
    }

    public TriState slime() {
        if (maySlime && mayNotSlime) {
            return TriState.UNKNOWN;
        }
        return TriState.of(maySlime);
    }

    public TriState suppressesBounce() {
        if (maySuppressBounce && mayNotSuppressBounce) {
            return TriState.UNKNOWN;
        }
        return TriState.of(maySuppressBounce);
    }

    private void include(PossibleBlock block, Consumer<BlockState> into) {
        switch (block) {
            case PossibleBlock.Certain(BlockState state) -> into.accept(state);
            case PossibleBlock.Either(BlockState first, BlockState second) -> {
                into.accept(first);
                into.accept(second);
            }
            case PossibleBlock.Unknown(List<BlockSummary> oneOf) -> {
                if (oneOf == null) {
                    includeAnyBlock();
                    return;
                }
                for (int index = 0; index < oneOf.size(); index++) {
                    into.accept(oneOf.get(index).anyState());
                }
            }
        }
    }

    // Entity.getBlockSpeedFactor, getBlockJumpFactor: the block at the feet, and the one below if that changes nothing
    private void includeFeet(BlockState state) {
        boolean inWater = BlockType.WATER.equals(state.type()) || BlockType.BUBBLE_COLUMN.equals(state.type());
        if (state.speedFactor() != 1.0F || inWater) {
            speedFactor.include(state.speedFactor());
        } else {
            speedOfBelow = true;
        }
        if (state.jumpFactor() != 1.0F) {
            jumpFactor.include(state.jumpFactor());
        } else {
            jumpOfBelow = true;
        }
    }

    // Entity.getBlockPosBelowThatAffectsMyMovement
    private void includeAffecting(BlockState state) {
        includeFriction(state.friction());
        if (speedOfBelow) {
            speedFactor.include(state.speedFactor());
        }
        if (jumpOfBelow) {
            jumpFactor.include(state.jumpFactor());
        }
    }

    // Entity.getOnPosLegacy
    private void includeLandedOn(BlockState state) {
        bounce.include(bounce(state));
        boolean isSlime = BlockType.SLIME_BLOCK.equals(state.type());
        maySlime |= isSlime;
        mayNotSlime |= !isSlime;
        boolean suppressesBounce = bounceTag.suppresses(state.type());
        maySuppressBounce |= suppressesBounce;
        mayNotSuppressBounce |= !suppressesBounce;
    }

    // the lowest apart from the rest, so that a push and the drag behind it are of the same block
    private void includeFriction(float blockFriction) {
        if (!friction.isEmpty() && blockFriction < friction.min()) {
            slipperyFriction.include(friction);
            minFriction.clear();
        }
        friction.include(blockFriction);
        (blockFriction > friction.min() ? slipperyFriction : minFriction).include(blockFriction);
    }

    private void includeAnyBlock() {
        includeFriction(DEFAULT_FRICTION);
        includeFriction(MIN_SLIPPERY);
        includeFriction(MAX_FRICTION);
        speedOfBelow = true;
        jumpOfBelow = true;
        speedFactor.include(MIN_SPEED_FACTOR).include(1.0);
        jumpFactor.include(MIN_JUMP_FACTOR).include(1.0);
        bounce.include(0.0).include(MAX_BOUNCE);
        maySlime = true;
        mayNotSlime = true;
        maySuppressBounce = true;
        mayNotSuppressBounce = true;
    }

    private float bounce(BlockState state) {
        return bounce(state, restitutesMovement);
    }

    static float bounce(BlockState state, boolean restitutesMovement) {
        if (restitutesMovement) {
            return state.bounceRestitution();
        }
        if (BlockType.SLIME_BLOCK.equals(state.type())) {
            return SLIME_BOUNCE;
        }
        return BlockKinds.isBed(state.type()) ? BED_BOUNCE : 0.0F;
    }
}
