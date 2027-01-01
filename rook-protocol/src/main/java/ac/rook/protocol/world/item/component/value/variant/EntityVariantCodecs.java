/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.variant;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.constant.SparseConstantCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.world.entity.variant.AxolotlVariant;
import ac.rook.protocol.world.entity.variant.FoxVariant;
import ac.rook.protocol.world.entity.variant.HorseVariant;
import ac.rook.protocol.world.entity.variant.LlamaVariant;
import ac.rook.protocol.world.entity.variant.MushroomCowVariant;
import ac.rook.protocol.world.entity.variant.ParrotVariant;
import ac.rook.protocol.world.entity.variant.RabbitVariant;
import ac.rook.protocol.world.entity.variant.SalmonVariant;
import ac.rook.protocol.world.entity.variant.TropicalFishPattern;

import java.util.List;
import java.util.Map;

// an unknown id reads as vanilla's map of the ids gives it, read in vanilla 1.21.5 and 26.3
public final class EntityVariantCodecs {
    private static final int LARGE_BODY = 1;
    private static final int PATTERN_SHIFT = 8;

    public Codec<AxolotlVariant> axolotl() {
        return new ConstantCodec<>(
                new VarIntCodec(),
                OutOfBounds.ZERO,
                List.of(
                        AxolotlVariant.LUCY,
                        AxolotlVariant.WILD,
                        AxolotlVariant.GOLD,
                        AxolotlVariant.CYAN,
                        AxolotlVariant.BLUE));
    }

    public Codec<FoxVariant> fox() {
        return new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, List.of(FoxVariant.RED, FoxVariant.SNOW));
    }

    public Codec<HorseVariant> horse() {
        return new ConstantCodec<>(new VarIntCodec(), OutOfBounds.WRAP, horses());
    }

    public List<HorseVariant> horses() {
        return List.of(
                HorseVariant.WHITE,
                HorseVariant.CREAMY,
                HorseVariant.CHESTNUT,
                HorseVariant.BROWN,
                HorseVariant.BLACK,
                HorseVariant.GRAY,
                HorseVariant.DARK_BROWN);
    }

    public Codec<LlamaVariant> llama() {
        return new ConstantCodec<>(
                new VarIntCodec(),
                OutOfBounds.CLAMP,
                List.of(LlamaVariant.CREAMY, LlamaVariant.WHITE, LlamaVariant.BROWN, LlamaVariant.GRAY));
    }

    public Codec<MushroomCowVariant> mushroomCow() {
        return new ConstantCodec<>(
                new VarIntCodec(), OutOfBounds.CLAMP, List.of(MushroomCowVariant.RED, MushroomCowVariant.BROWN));
    }

    public Codec<ParrotVariant> parrot() {
        return new ConstantCodec<>(new VarIntCodec(), OutOfBounds.CLAMP, parrots());
    }

    public List<ParrotVariant> parrots() {
        return List.of(
                ParrotVariant.RED_BLUE,
                ParrotVariant.BLUE,
                ParrotVariant.GREEN,
                ParrotVariant.YELLOW_BLUE,
                ParrotVariant.GRAY);
    }

    public Codec<RabbitVariant> rabbit() {
        return rabbit(new VarIntCodec());
    }

    public Codec<RabbitVariant> rabbit(NumberCodec id) {
        return new SparseConstantCodec<>(
                id,
                Map.of(
                        0, RabbitVariant.BROWN,
                        1, RabbitVariant.WHITE,
                        2, RabbitVariant.BLACK,
                        3, RabbitVariant.WHITE_SPLOTCHED,
                        4, RabbitVariant.GOLD,
                        5, RabbitVariant.SALT,
                        99, RabbitVariant.EVIL),
                RabbitVariant.BROWN);
    }

    public Codec<SalmonVariant> salmon() {
        return new ConstantCodec<>(
                new VarIntCodec(),
                OutOfBounds.CLAMP,
                List.of(SalmonVariant.SMALL, SalmonVariant.MEDIUM, SalmonVariant.LARGE));
    }

    // a pattern's id is its body, 0 for small and 1 for large, with its place among that body's patterns above it
    public Codec<TropicalFishPattern> tropicalFish() {
        return new SparseConstantCodec<>(tropicalFishPatterns(), TropicalFishPattern.KOB);
    }

    public Map<Integer, TropicalFishPattern> tropicalFishPatterns() {
        return Map.ofEntries(
                Map.entry(pattern(0, 0), TropicalFishPattern.KOB),
                Map.entry(pattern(0, 1), TropicalFishPattern.SUNSTREAK),
                Map.entry(pattern(0, 2), TropicalFishPattern.SNOOPER),
                Map.entry(pattern(0, 3), TropicalFishPattern.DASHER),
                Map.entry(pattern(0, 4), TropicalFishPattern.BRINELY),
                Map.entry(pattern(0, 5), TropicalFishPattern.SPOTTY),
                Map.entry(pattern(LARGE_BODY, 0), TropicalFishPattern.FLOPPER),
                Map.entry(pattern(LARGE_BODY, 1), TropicalFishPattern.STRIPEY),
                Map.entry(pattern(LARGE_BODY, 2), TropicalFishPattern.GLITTER),
                Map.entry(pattern(LARGE_BODY, 3), TropicalFishPattern.BLOCKFISH),
                Map.entry(pattern(LARGE_BODY, 4), TropicalFishPattern.BETTY),
                Map.entry(pattern(LARGE_BODY, 5), TropicalFishPattern.CLAYFISH));
    }

    private static int pattern(int body, int index) {
        return body | index << PATTERN_SHIFT;
    }
}
