/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.predicate;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;

public final class AdventureModePredicateCodec implements Codec<AdventureModePredicate> {
    private static final NumberCodec FLAG = new BooleanCodec();

    private final ListCodec<BlockPredicate> predicates;
    private final boolean showInTooltip;

    // through 1.21.4 a flag of the tooltip follows the tests
    public AdventureModePredicateCodec(Codec<BlockPredicate> predicate, boolean showInTooltip) {
        this.predicates = new ListCodec<>(predicate);
        this.showInTooltip = showInTooltip;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = predicates.skip(buffer, index, end);
        return at < 0 || !showInTooltip ? at : FLAG.skip(buffer, at, end);
    }

    @Override
    public AdventureModePredicate decode(Buffer buffer, int index) {
        AdventureModePredicate predicate = AdventureModePredicate.of(predicates.decode(buffer, index));
        if (!showInTooltip) {
            return predicate;
        }
        int flagAt = predicates.skip(buffer, index, buffer.length());
        return predicate.withShowInTooltip(FLAG.decode(buffer, flagAt) != 0);
    }

    @Override
    public int encode(Buffer buffer, int index, AdventureModePredicate value) {
        int at = predicates.encode(buffer, index, value.predicates());
        return showInTooltip ? FLAG.encode(buffer, at, value.showInTooltip() ? 1 : 0) : at;
    }
}
