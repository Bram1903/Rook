/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle;

import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.codec.BlockStateCodec;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.codec.ItemStackCodecs;
import ac.rook.protocol.world.particle.color.ColorParticle;
import ac.rook.protocol.world.particle.effect.PowerParticle;
import ac.rook.protocol.world.particle.effect.SpellParticle;
import ac.rook.protocol.world.particle.options.NoOptions;
import ac.rook.protocol.world.particle.options.OptionFormats;
import ac.rook.protocol.world.particle.options.OptionsCodec;
import ac.rook.protocol.world.particle.options.OptionsFormat;
import ac.rook.protocol.world.particle.options.ParticleOptions;
import ac.rook.protocol.world.particle.options.UnknownOptions;
import ac.rook.protocol.world.particle.water.BubbleColumnUpParticle;
import ac.rook.protocol.world.particle.water.WaterCurrentDownParticle;

import java.util.Map;

public final class ParticleKinds {
    private static final int WHITE = -1;
    private static final float OLD_CURRENT_RADIUS = 0.6F;

    private final ItemStackCodecs stacks = new ItemStackCodecs();
    private final Map<ParticleType, OptionFormats> formats;

    public ParticleKinds() {
        OptionFormats block = new OptionFormats(
                (type, protocol) -> ParticleOptions.block(type, new BlockStateCodec(protocol.blockStates())));
        OptionFormats item = new OptionFormats(stack(stacks.nonEmpty())).from(Release.V26_1, stack(stacks.template()));
        OptionFormats dust = new OptionFormats((type, protocol) -> ParticleOptions.dust());
        OptionFormats transition = new OptionFormats((type, protocol) -> ParticleOptions.dustTransition());
        OptionFormats spell = new OptionFormats((type, protocol) -> new NoOptions(new SpellParticle(type, WHITE, 1.0F)))
                .from(Release.V1_21_9, (type, protocol) -> ParticleOptions.spell(type));
        OptionFormats power = new OptionFormats((type, protocol) -> new NoOptions(new PowerParticle(type, 1.0F)))
                .from(Release.V1_21_9, (type, protocol) -> ParticleOptions.power(type));
        OptionFormats vibration = new OptionFormats((type, protocol) -> ParticleOptions.vibration());
        OptionFormats trail = new OptionFormats((type, protocol) -> ParticleOptions.trail());
        OptionFormats geyser = new OptionFormats((type, protocol) -> ParticleOptions.geyser(type));
        OptionFormats geyserBase = new OptionFormats((type, protocol) -> ParticleOptions.geyserBase(type));

        this.formats = Map.ofEntries(
                Map.entry(ParticleType.BLOCK, block),
                Map.entry(ParticleType.BLOCKDUST, block),
                Map.entry(ParticleType.FALLING_DUST, block),
                Map.entry(ParticleType.BLOCK_MARKER, block),
                Map.entry(ParticleType.DUST_PILLAR, block),
                Map.entry(ParticleType.BLOCK_CRUMBLE, block),
                Map.entry(ParticleType.ITEM, item),
                Map.entry(ParticleType.DUST, dust),
                Map.entry(ParticleType.DUST_COLOR_TRANSITION, transition),
                Map.entry(
                        ParticleType.ENTITY_EFFECT, new OptionFormats((type, protocol) -> ParticleOptions.color(type))),
                Map.entry(ParticleType.TINTED_LEAVES, colorFrom(Release.V1_21_5)),
                Map.entry(ParticleType.FLASH, colorFrom(Release.V1_21_9)),
                Map.entry(ParticleType.EFFECT, spell),
                Map.entry(ParticleType.INSTANT_EFFECT, spell),
                Map.entry(ParticleType.DRAGON_BREATH, power),
                Map.entry(ParticleType.VIBRATION, vibration),
                Map.entry(
                        ParticleType.SCULK_CHARGE,
                        new OptionFormats((type, protocol) -> ParticleOptions.sculkCharge())),
                Map.entry(ParticleType.SHRIEK, new OptionFormats((type, protocol) -> ParticleOptions.shriek())),
                Map.entry(ParticleType.TRAIL, trail),
                Map.entry(ParticleType.GEYSER, geyser),
                Map.entry(ParticleType.GEYSER_PLUME, geyser),
                Map.entry(ParticleType.GEYSER_BASE, geyserBase),
                Map.entry(ParticleType.GEYSER_POOF, geyserBase),
                Map.entry(
                        ParticleType.BUBBLE_COLUMN_UP,
                        new OptionFormats((type, protocol) -> new NoOptions(new BubbleColumnUpParticle(0.0F)))
                                .from(Release.V26_4, (type, protocol) -> ParticleOptions.bubbleColumnUp())),
                Map.entry(
                        ParticleType.CURRENT_DOWN,
                        new OptionFormats((type, protocol) ->
                                        new NoOptions(new WaterCurrentDownParticle(OLD_CURRENT_RADIUS)))
                                .from(Release.V26_4, (type, protocol) -> ParticleOptions.waterCurrentDown())));
    }

    public OptionsCodec on(ParticleType type, ProtocolIds protocol) {
        OptionFormats kind = formats.get(type);
        if (kind != null) {
            return kind.on(type, protocol);
        }
        return type.identifier().namespace().equals(Identifier.DEFAULT_NAMESPACE)
                ? new NoOptions(Particle.of(type))
                : new UnknownOptions(type);
    }

    private static OptionFormats colorFrom(Release from) {
        return new OptionFormats((type, protocol) -> new NoOptions(new ColorParticle(type, WHITE)))
                .from(from, (type, protocol) -> ParticleOptions.color(type));
    }

    private static OptionsFormat stack(CodecByProtocol<ItemStack> codec) {
        return (type, protocol) -> ParticleOptions.item(type, codec.on(protocol));
    }
}
