/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.trading;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.composite.ThreePartCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.codec.ItemStackCodecs;

// MerchantOffer.writeToStream
public final class MerchantOfferCodec implements Codec<MerchantOffer> {
    private static final int USES = Byte.BYTES;
    private static final int MAX_USES = USES + Integer.BYTES;
    private static final int XP = MAX_USES + Integer.BYTES;
    private static final int SPECIAL_PRICE_DIFF = XP + Integer.BYTES;
    private static final int PRICE_MULTIPLIER = SPECIAL_PRICE_DIFF + Integer.BYTES;
    private static final int DEMAND = PRICE_MULTIPLIER + Float.BYTES;
    private static final int NUMBERS = DEMAND + Integer.BYTES;

    private final Codec<ItemCost> cost;
    private final Codec<ItemStack> result;
    private final NullableCodec<ItemCost> costB;

    private MerchantOfferCodec(Codec<ItemCost> cost, Codec<ItemStack> result) {
        this.cost = cost;
        this.result = result;
        this.costB = new OptionalValueCodec<>(cost);
    }

    public static CodecByProtocol<MerchantOffer> byProtocol() {
        ItemStackCodecs stacks = new ItemStackCodecs();
        CodecByProtocol<ItemStack> result = stacks.nonEmpty();
        return protocol -> {
            Codec<ItemCost> cost = new ThreePartCodec<>(
                    new RegistryEntryCodecByProtocol<>(Registries.ITEM).on(protocol),
                    ItemCost::item,
                    BoxedCodec.ofInt(new VarIntCodec()),
                    ItemCost::count,
                    stacks.exactComponents().on(protocol),
                    ItemCost::components,
                    ItemCost::new);
            return new MerchantOfferCodec(cost, result.on(protocol));
        };
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = cost.skip(buffer, index, end);
        at = at < 0 ? -1 : result.skip(buffer, at, end);
        at = at < 0 ? -1 : costB.skip(buffer, at, end);
        return at < 0 || end - at < NUMBERS ? -1 : at + NUMBERS;
    }

    @Override
    public MerchantOffer decode(Buffer buffer, int index) {
        int end = buffer.length();
        int resultAt = cost.skip(buffer, index, end);
        int costBAt = result.skip(buffer, resultAt, end);
        int at = costB.skip(buffer, costBAt, end);
        return new MerchantOffer(
                cost.decode(buffer, index),
                result.decode(buffer, resultAt),
                costB.decode(buffer, costBAt),
                buffer.byteAt(at) != 0,
                buffer.intAt(at + USES),
                buffer.intAt(at + MAX_USES),
                buffer.intAt(at + XP),
                buffer.intAt(at + SPECIAL_PRICE_DIFF),
                Float.intBitsToFloat(buffer.intAt(at + PRICE_MULTIPLIER)),
                buffer.intAt(at + DEMAND));
    }

    @Override
    public int encode(Buffer buffer, int index, MerchantOffer value) {
        int at = cost.encode(buffer, index, value.costA());
        at = result.encode(buffer, at, value.result());
        at = costB.encode(buffer, at, value.costB());
        buffer.putByte(at, (byte) (value.outOfStock() ? 1 : 0));
        buffer.putInt(at + USES, value.uses());
        buffer.putInt(at + MAX_USES, value.maxUses());
        buffer.putInt(at + XP, value.xp());
        buffer.putInt(at + SPECIAL_PRICE_DIFF, value.specialPriceDiff());
        buffer.putInt(at + PRICE_MULTIPLIER, Float.floatToRawIntBits(value.priceMultiplier()));
        buffer.putInt(at + DEMAND, value.demand());
        return at + NUMBERS;
    }
}
