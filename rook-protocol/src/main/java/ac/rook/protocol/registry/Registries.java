/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry;

import ac.rook.protocol.chat.type.ChatType;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.entity.BlockEntityType;
import ac.rook.protocol.world.block.pattern.BannerPattern;
import ac.rook.protocol.world.block.pattern.DecoratedPotPattern;
import ac.rook.protocol.world.block.transformer.BlockTransformer;
import ac.rook.protocol.world.damage.DamageType;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.dimension.clock.WorldClock;
import ac.rook.protocol.world.effect.MobEffect;
import ac.rook.protocol.world.effect.Potion;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.variant.cat.CatSoundVariant;
import ac.rook.protocol.world.entity.variant.cat.CatVariant;
import ac.rook.protocol.world.entity.variant.chicken.ChickenSoundVariant;
import ac.rook.protocol.world.entity.variant.chicken.ChickenVariant;
import ac.rook.protocol.world.entity.variant.cow.CowSoundVariant;
import ac.rook.protocol.world.entity.variant.cow.CowVariant;
import ac.rook.protocol.world.entity.variant.frog.FrogVariant;
import ac.rook.protocol.world.entity.variant.nautilus.ZombieNautilusVariant;
import ac.rook.protocol.world.entity.variant.painting.PaintingVariant;
import ac.rook.protocol.world.entity.variant.pig.PigSoundVariant;
import ac.rook.protocol.world.entity.variant.pig.PigVariant;
import ac.rook.protocol.world.entity.variant.wolf.WolfSoundVariant;
import ac.rook.protocol.world.entity.variant.wolf.WolfVariant;
import ac.rook.protocol.world.entity.villager.VillagerProfession;
import ac.rook.protocol.world.entity.villager.VillagerType;
import ac.rook.protocol.world.inventory.MenuType;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.predicate.DataComponentPredicateType;
import ac.rook.protocol.world.item.enchantment.Enchantment;
import ac.rook.protocol.world.item.instrument.Instrument;
import ac.rook.protocol.world.item.jukebox.JukeboxSong;
import ac.rook.protocol.world.item.trim.material.TrimMaterial;
import ac.rook.protocol.world.item.trim.pattern.TrimPattern;
import ac.rook.protocol.world.level.biome.Biome;
import ac.rook.protocol.world.level.material.Fluid;
import ac.rook.protocol.world.map.MapDecorationType;
import ac.rook.protocol.world.particle.ParticleType;
import ac.rook.protocol.world.sound.SoundEvent;

public final class Registries {
    public static final RegistryKey<BlockType> BLOCK = new RegistryKey<>(Identifier.withDefaultNamespace("block"));
    public static final RegistryKey<Fluid> FLUID = new RegistryKey<>(Identifier.withDefaultNamespace("fluid"));
    public static final RegistryKey<ItemType> ITEM = new RegistryKey<>(Identifier.withDefaultNamespace("item"));
    public static final RegistryKey<EntityType> ENTITY_TYPE =
            new RegistryKey<>(Identifier.withDefaultNamespace("entity_type"));
    public static final RegistryKey<SoundEvent> SOUND_EVENT =
            new RegistryKey<>(Identifier.withDefaultNamespace("sound_event"));
    public static final RegistryKey<MobEffect> MOB_EFFECT =
            new RegistryKey<>(Identifier.withDefaultNamespace("mob_effect"));
    public static final RegistryKey<Attribute> ATTRIBUTE =
            new RegistryKey<>(Identifier.withDefaultNamespace("attribute"));

    public static final RegistryKey<ParticleType> PARTICLE_TYPE =
            new RegistryKey<>(Identifier.withDefaultNamespace("particle_type"));

    public static final RegistryKey<Potion> POTION = new RegistryKey<>(Identifier.withDefaultNamespace("potion"));
    public static final RegistryKey<VillagerType> VILLAGER_TYPE =
            new RegistryKey<>(Identifier.withDefaultNamespace("villager_type"));
    public static final RegistryKey<VillagerProfession> VILLAGER_PROFESSION =
            new RegistryKey<>(Identifier.withDefaultNamespace("villager_profession"));

    public static final RegistryKey<MapDecorationType> MAP_DECORATION_TYPE =
            new RegistryKey<>(Identifier.withDefaultNamespace("map_decoration_type"));

    public static final RegistryKey<BlockEntityType> BLOCK_ENTITY_TYPE =
            new RegistryKey<>(Identifier.withDefaultNamespace("block_entity_type"));

    public static final RegistryKey<MenuType> MENU = new RegistryKey<>(Identifier.withDefaultNamespace("menu"));

    public static final RegistryKey<Biome> BIOME = new RegistryKey<>(Identifier.withDefaultNamespace("worldgen/biome"));

    public static final RegistryKey<DimensionType> DIMENSION_TYPE =
            new RegistryKey<>(Identifier.withDefaultNamespace("dimension_type"));

    public static final RegistryKey<WorldClock> WORLD_CLOCK =
            new RegistryKey<>(Identifier.withDefaultNamespace("world_clock"));

    public static final RegistryKey<ChatType> CHAT_TYPE =
            new RegistryKey<>(Identifier.withDefaultNamespace("chat_type"));

    public static final RegistryKey<DamageType> DAMAGE_TYPE =
            new RegistryKey<>(Identifier.withDefaultNamespace("damage_type"));

    public static final RegistryKey<Enchantment> ENCHANTMENT =
            new RegistryKey<>(Identifier.withDefaultNamespace("enchantment"));

    public static final RegistryKey<DataComponentPredicateType> DATA_COMPONENT_PREDICATE_TYPE =
            new RegistryKey<>(Identifier.withDefaultNamespace("data_component_predicate_type"));

    public static final RegistryKey<TrimMaterial> TRIM_MATERIAL =
            new RegistryKey<>(Identifier.withDefaultNamespace("trim_material"));

    public static final RegistryKey<TrimPattern> TRIM_PATTERN =
            new RegistryKey<>(Identifier.withDefaultNamespace("trim_pattern"));

    public static final RegistryKey<Instrument> INSTRUMENT =
            new RegistryKey<>(Identifier.withDefaultNamespace("instrument"));

    public static final RegistryKey<JukeboxSong> JUKEBOX_SONG =
            new RegistryKey<>(Identifier.withDefaultNamespace("jukebox_song"));

    public static final RegistryKey<BannerPattern> BANNER_PATTERN =
            new RegistryKey<>(Identifier.withDefaultNamespace("banner_pattern"));

    public static final RegistryKey<DecoratedPotPattern> DECORATED_POT_PATTERN =
            new RegistryKey<>(Identifier.withDefaultNamespace("decorated_pot_pattern"));

    public static final RegistryKey<BlockTransformer> BLOCK_TRANSFORMER =
            new RegistryKey<>(Identifier.withDefaultNamespace("block_transformer"));

    public static final RegistryKey<PaintingVariant> PAINTING_VARIANT =
            new RegistryKey<>(Identifier.withDefaultNamespace("painting_variant"));

    public static final RegistryKey<WolfVariant> WOLF_VARIANT =
            new RegistryKey<>(Identifier.withDefaultNamespace("wolf_variant"));

    public static final RegistryKey<WolfSoundVariant> WOLF_SOUND_VARIANT =
            new RegistryKey<>(Identifier.withDefaultNamespace("wolf_sound_variant"));

    public static final RegistryKey<CatVariant> CAT_VARIANT =
            new RegistryKey<>(Identifier.withDefaultNamespace("cat_variant"));

    public static final RegistryKey<CatSoundVariant> CAT_SOUND_VARIANT =
            new RegistryKey<>(Identifier.withDefaultNamespace("cat_sound_variant"));

    public static final RegistryKey<FrogVariant> FROG_VARIANT =
            new RegistryKey<>(Identifier.withDefaultNamespace("frog_variant"));

    public static final RegistryKey<PigVariant> PIG_VARIANT =
            new RegistryKey<>(Identifier.withDefaultNamespace("pig_variant"));

    public static final RegistryKey<PigSoundVariant> PIG_SOUND_VARIANT =
            new RegistryKey<>(Identifier.withDefaultNamespace("pig_sound_variant"));

    public static final RegistryKey<CowVariant> COW_VARIANT =
            new RegistryKey<>(Identifier.withDefaultNamespace("cow_variant"));

    public static final RegistryKey<CowSoundVariant> COW_SOUND_VARIANT =
            new RegistryKey<>(Identifier.withDefaultNamespace("cow_sound_variant"));

    public static final RegistryKey<ChickenVariant> CHICKEN_VARIANT =
            new RegistryKey<>(Identifier.withDefaultNamespace("chicken_variant"));

    public static final RegistryKey<ChickenSoundVariant> CHICKEN_SOUND_VARIANT =
            new RegistryKey<>(Identifier.withDefaultNamespace("chicken_sound_variant"));

    public static final RegistryKey<ZombieNautilusVariant> ZOMBIE_NAUTILUS_VARIANT =
            new RegistryKey<>(Identifier.withDefaultNamespace("zombie_nautilus_variant"));

    private Registries() {}
}
