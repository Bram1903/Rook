/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.block;

import ac.rook.core.state.TriState;
import ac.rook.core.world.block.shape.CertainOutline;
import ac.rook.core.world.block.shape.Outline;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

public sealed interface PossibleBlock {

    Unknown ANY = new Unknown(null);
    PossibleBlock UNKNOWN = ANY;

    default TriState matches(Predicate<BlockState> test) {
        return matches(Predicate::test, test);
    }

    default <A> TriState matches(BiPredicate<? super A, BlockState> test, A argument) {
        return switch (this) {
            case Certain(BlockState state) -> TriState.of(test.test(argument, state));
            case Either(BlockState first, BlockState second) -> {
                boolean matches = test.test(argument, first);
                yield matches == test.test(argument, second) ? TriState.of(matches) : TriState.UNKNOWN;
            }
            case Unknown _ -> TriState.UNKNOWN;
        };
    }

    default boolean mayBe(Predicate<BlockType> test) {
        return switch (this) {
            case Certain(BlockState state) -> test.test(state.type());
            case Either(BlockState first, BlockState second) -> test.test(first.type()) || test.test(second.type());
            case Unknown(List<BlockSummary> oneOf) ->
                oneOf == null || oneOf.stream().anyMatch(block -> test.test(block.type()));
        };
    }

    default TriState matches(BlockType type, Predicate<BlockState> test) {
        return mayBe(type) ? matches(state -> type.equals(state.type()) && test.test(state)) : TriState.FALSE;
    }

    private boolean mayBe(BlockType type) {
        return switch (this) {
            case Certain(BlockState state) -> type.equals(state.type());
            case Either(BlockState first, BlockState second) -> type.equals(first.type()) || type.equals(second.type());
            case Unknown _ -> mayBe(type::equals);
        };
    }

    default TriState is(BlockType type) {
        return this instanceof Unknown unknown && unknown.isOnly(type) ? TriState.TRUE : matches(type, _ -> true);
    }

    default TriState isOneOf(Set<BlockType> types) {
        return matches((expected, state) -> expected.contains(state.type()), types);
    }

    record Certain(BlockState state) implements PossibleBlock {}

    record Either(BlockState first, BlockState second) implements PossibleBlock {}

    record Unknown(@Nullable List<BlockSummary> oneOf) implements PossibleBlock {

        public boolean mayBeAnyBlock() {
            return oneOf == null;
        }

        // BlockGetter.clip meets no block without an outline
        public boolean withoutOutline() {
            for (int index = 0; oneOf != null && index < oneOf.size(); index++) {
                if (oneOf.get(index).outline() != Outline.NONE) {
                    return false;
                }
            }
            return oneOf != null;
        }

        public boolean isFullBlock() {
            for (int index = 0; oneOf != null && index < oneOf.size(); index++) {
                if (!oneOf.get(index).isFullBlock()) {
                    return false;
                }
            }
            return oneOf != null && !oneOf.isEmpty();
        }

        public boolean outlineKnown() {
            for (int index = 0; oneOf != null && index < oneOf.size(); index++) {
                if (oneOf.get(index).possibleOutlines().isEmpty()) {
                    return false;
                }
            }
            return oneOf != null;
        }

        public Shape certainOutline() {
            if (oneOf == null || oneOf.isEmpty()) {
                return CertainOutline.NONE;
            }
            ShapeUpdate update = shapeUpdate();
            if (update != null) {
                return update.solid();
            }
            Outline outline = oneOf.getFirst().outline();
            for (int index = 1; index < oneOf.size(); index++) {
                outline = outline.or(oneOf.get(index).outline());
            }
            return outline.solid();
        }

        public @Nullable ShapeUpdate shapeUpdate() {
            return oneOf != null && oneOf.size() == 1 ? oneOf.getFirst().shapeUpdate() : null;
        }

        public boolean isOnly(BlockType type) {
            return oneOf != null && oneOf.size() == 1 && oneOf.getFirst().type().equals(type);
        }

        @Override
        public TriState isOneOf(Set<BlockType> types) {
            if (oneOf == null || oneOf.isEmpty()) {
                return TriState.UNKNOWN;
            }
            int among = 0;
            for (int index = 0; index < oneOf.size(); index++) {
                if (types.contains(oneOf.get(index).type())) {
                    among++;
                }
            }
            if (among == 0) {
                return TriState.FALSE;
            }
            return among == oneOf.size() ? TriState.TRUE : TriState.UNKNOWN;
        }
    }
}
