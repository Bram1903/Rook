/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.attribute.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.floating.DoubleCodec;
import ac.rook.protocol.world.entity.attribute.AttributeModifier;
import ac.rook.protocol.world.entity.attribute.AttributeModifier.Operation;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

public final class AttributeModifierCodec<I> implements Codec<AttributeModifier> {
    private static final NumberCodec AMOUNT = new DoubleCodec();

    private final Codec<I> id;
    private final Function<AttributeModifier, @Nullable I> idOf;
    private final Maker<I> maker;
    private final Codec<Operation> operation;

    public AttributeModifierCodec(
            Codec<I> id, Function<AttributeModifier, @Nullable I> idOf, Maker<I> maker, Codec<Operation> operation) {
        this.id = id;
        this.idOf = idOf;
        this.maker = maker;
        this.operation = operation;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = id.skip(buffer, index, end);
        at = at < 0 ? -1 : AMOUNT.skip(buffer, at, end);
        return at < 0 ? -1 : operation.skip(buffer, at, end);
    }

    @Override
    public AttributeModifier decode(Buffer buffer, int index) {
        int amount = id.skip(buffer, index, buffer.length());
        int operationAt = AMOUNT.skip(buffer, amount, buffer.length());
        return maker.create(
                id.decode(buffer, index),
                Double.longBitsToDouble(AMOUNT.decode(buffer, amount)),
                operation.decode(buffer, operationAt));
    }

    @Override
    public int encode(Buffer buffer, int index, AttributeModifier value) {
        I sent = idOf.apply(value);
        if (sent == null) {
            throw new IllegalArgumentException("No id of the kind this release sends for " + value);
        }
        int at = id.encode(buffer, index, sent);
        at = AMOUNT.encode(buffer, at, Double.doubleToRawLongBits(value.amount()));
        return operation.encode(buffer, at, value.operation());
    }

    public interface Maker<I> {

        AttributeModifier create(I id, double amount, Operation operation);
    }
}
