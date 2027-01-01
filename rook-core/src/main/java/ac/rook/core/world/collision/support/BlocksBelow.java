/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.support;

import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.block.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Predicate;

// Entity.getOnPos: the block that deep below the entity, in the column of the one that supports it
public final class BlocksBelow {

    private final PacketWorld world;
    private final BlockRange blocks = new BlockRange();

    public BlocksBelow(PacketWorld world) {
        this.world = world;
    }

    public void forEach(SupportingBlocks support, MutableBox at, double depth, Consumer<PossibleBlock> into) {
        int maxY = BlockPosition.floor(at.maxY() - depth);
        for (int y = BlockPosition.floor(at.minY() - depth); y <= maxY; y++) {
            if (!support.found()) {
                forEach(support.area(), y, into);
            }
            for (int index = 0; index < support.count(); index++) {
                into.accept(world.block(support.x(index), y, support.z(index)));
            }
            if (support.none().canBeTrue()) {
                forEach(at, y, into);
            }
        }
    }

    public void forEach(MutableBox at, int y, Consumer<PossibleBlock> into) {
        blocks.set(at.minX(), y, at.minZ(), at.maxX(), y, at.maxZ());
        while (blocks.next()) {
            into.accept(world.block(blocks.x(), y, blocks.z()));
        }
    }

    public static boolean tooLarge(SupportingBlocks support, MutableBox at) {
        return BlockArea.tooLarge(at) || !support.found() && BlockArea.tooLarge(support.area());
    }

    public TriState matches(SupportingBlocks support, MutableBox at, double depth, Predicate<BlockState> test) {
        if (tooLarge(support, at)) {
            return TriState.UNKNOWN;
        }
        Match match = new Match(test);
        forEach(support, at, depth, match);
        return match.matches == null ? TriState.UNKNOWN : match.matches;
    }

    private static final class Match implements Consumer<PossibleBlock> {

        private final Predicate<BlockState> test;
        private @Nullable TriState matches;

        private Match(Predicate<BlockState> test) {
            this.test = test;
        }

        @Override
        public void accept(PossibleBlock block) {
            TriState match = block.matches(test);
            matches = matches == null ? match : TriState.oneOf(matches, match);
        }
    }
}
