/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle.options;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.composite.CompositeCodec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.composite.ThreePartCodec;
import ac.rook.protocol.codec.geometry.vector.Vector3dCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.level.gameevent.PositionSourceCodec;
import ac.rook.protocol.world.particle.BlockParticle;
import ac.rook.protocol.world.particle.ItemParticle;
import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.ParticleType;
import ac.rook.protocol.world.particle.color.ColorParticle;
import ac.rook.protocol.world.particle.color.DustColorTransitionParticle;
import ac.rook.protocol.world.particle.color.DustParticle;
import ac.rook.protocol.world.particle.color.TrailParticle;
import ac.rook.protocol.world.particle.effect.PowerParticle;
import ac.rook.protocol.world.particle.effect.SpellParticle;
import ac.rook.protocol.world.particle.sculk.SculkChargeParticle;
import ac.rook.protocol.world.particle.sculk.ShriekParticle;
import ac.rook.protocol.world.particle.sculk.VibrationParticle;
import ac.rook.protocol.world.particle.water.BubbleColumnUpParticle;
import ac.rook.protocol.world.particle.water.GeyserBaseParticle;
import ac.rook.protocol.world.particle.water.GeyserParticle;
import ac.rook.protocol.world.particle.water.WaterCurrentDownParticle;

import java.util.function.BiFunction;
import java.util.function.Function;

public final class ParticleOptions {

    private static final Codec<Integer> INT = BoxedCodec.ofInt(new IntCodec());
    private static final Codec<Integer> VAR_INT = BoxedCodec.ofInt(new VarIntCodec());
    private static final Codec<Float> FLOAT = BoxedCodec.ofFloat(new FloatCodec());

    private ParticleOptions() {}

    public static OptionsCodec block(ParticleType type, Codec<BlockState> state) {
        return one(BlockParticle.class, state, BlockParticle::blockState, read -> new BlockParticle(type, read));
    }

    public static OptionsCodec item(ParticleType type, Codec<ItemStack> stack) {
        return one(ItemParticle.class, stack, ItemParticle::itemStack, read -> new ItemParticle(type, read));
    }

    public static OptionsCodec color(ParticleType type) {
        return one(ColorParticle.class, INT, ColorParticle::color, color -> new ColorParticle(type, color));
    }

    public static OptionsCodec dust() {
        return two(DustParticle.class, INT, DustParticle::color, FLOAT, DustParticle::scale, DustParticle::new);
    }

    public static OptionsCodec dustTransition() {
        return new TypedOptions<>(
                DustColorTransitionParticle.class,
                new ThreePartCodec<>(
                        INT,
                        DustColorTransitionParticle::fromColor,
                        INT,
                        DustColorTransitionParticle::toColor,
                        FLOAT,
                        DustColorTransitionParticle::scale,
                        DustColorTransitionParticle::new));
    }

    public static OptionsCodec trail() {
        return new TypedOptions<>(
                TrailParticle.class,
                new ThreePartCodec<>(
                        new Vector3dCodec(),
                        TrailParticle::target,
                        INT,
                        TrailParticle::color,
                        VAR_INT,
                        TrailParticle::duration,
                        TrailParticle::new));
    }

    public static OptionsCodec power(ParticleType type) {
        return one(PowerParticle.class, FLOAT, PowerParticle::power, power -> new PowerParticle(type, power));
    }

    public static OptionsCodec spell(ParticleType type) {
        return two(
                SpellParticle.class,
                INT,
                SpellParticle::color,
                FLOAT,
                SpellParticle::power,
                (color, power) -> new SpellParticle(type, color, power));
    }

    public static OptionsCodec sculkCharge() {
        return one(SculkChargeParticle.class, FLOAT, SculkChargeParticle::roll, SculkChargeParticle::new);
    }

    public static OptionsCodec shriek() {
        return one(ShriekParticle.class, VAR_INT, ShriekParticle::delay, ShriekParticle::new);
    }

    public static OptionsCodec vibration() {
        return two(
                VibrationParticle.class,
                new PositionSourceCodec(),
                VibrationParticle::destination,
                VAR_INT,
                VibrationParticle::arrivalInTicks,
                VibrationParticle::new);
    }

    public static OptionsCodec geyser(ParticleType type) {
        return one(GeyserParticle.class, INT, GeyserParticle::waterBlocks, blocks -> new GeyserParticle(type, blocks));
    }

    public static OptionsCodec geyserBase(ParticleType type) {
        return two(
                GeyserBaseParticle.class,
                INT,
                GeyserBaseParticle::waterBlocks,
                FLOAT,
                GeyserBaseParticle::burstImpulseBase,
                (blocks, impulse) -> new GeyserBaseParticle(type, blocks, impulse));
    }

    public static OptionsCodec bubbleColumnUp() {
        return one(BubbleColumnUpParticle.class, FLOAT, BubbleColumnUpParticle::popChance, BubbleColumnUpParticle::new);
    }

    public static OptionsCodec waterCurrentDown() {
        return one(
                WaterCurrentDownParticle.class, FLOAT, WaterCurrentDownParticle::radius, WaterCurrentDownParticle::new);
    }

    private static <A, P extends Particle> OptionsCodec one(
            Class<P> type, Codec<A> codec, Function<P, A> write, Function<A, P> read) {
        return new TypedOptions<>(type, new MappedCodec<>(codec, read, write));
    }

    private static <A, B, P extends Particle> OptionsCodec two(
            Class<P> type,
            Codec<A> first,
            Function<P, A> firstOf,
            Codec<B> second,
            Function<P, B> secondOf,
            BiFunction<A, B, P> make) {
        return new TypedOptions<>(type, new CompositeCodec<>(first, firstOf, second, secondOf, make));
    }
}
