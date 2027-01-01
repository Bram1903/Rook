/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.entry;

import ac.rook.protocol.chat.type.ChatType;
import ac.rook.protocol.data.TableLibrary;
import ac.rook.protocol.registry.Registries;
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

import java.util.ArrayList;
import java.util.List;

public final class TypedRegistries {
    private final List<TypedRegistry<?>> all = List.of(
            new TypedRegistry<>(Registries.BLOCK, "registry/block", BlockType::new),
            new TypedRegistry<>(Registries.FLUID, "registry/fluid", Fluid::new),
            new TypedRegistry<>(Registries.ITEM, "registry/item", ItemType::new),
            new TypedRegistry<>(Registries.ENTITY_TYPE, "registry/entity_type", EntityType::new),
            new TypedRegistry<>(Registries.SOUND_EVENT, "registry/sound_event", SoundEvent::of),
            new TypedRegistry<>(Registries.MOB_EFFECT, "registry/mob_effect", MobEffect::new),
            new TypedRegistry<>(Registries.ATTRIBUTE, "registry/attribute", Attribute::new),
            new TypedRegistry<>(Registries.PARTICLE_TYPE, "registry/particle_type", ParticleType::new),
            new TypedRegistry<>(Registries.POTION, "registry/potion", Potion::new),
            new TypedRegistry<>(Registries.VILLAGER_TYPE, "registry/villager_type", VillagerType::new),
            new TypedRegistry<>(
                    Registries.VILLAGER_PROFESSION, "registry/villager_profession", VillagerProfession::new),
            new TypedRegistry<>(Registries.MAP_DECORATION_TYPE, "registry/map_decoration_type", MapDecorationType::new),
            new TypedRegistry<>(Registries.BLOCK_ENTITY_TYPE, "registry/block_entity_type", BlockEntityType::new),
            new TypedRegistry<>(Registries.MENU, "registry/menu", MenuType::new),
            new TypedRegistry<>(Registries.DIMENSION_TYPE, "registry/dimension_type", DimensionType::new),
            new TypedRegistry<>(Registries.BIOME, "registry/worldgen/biome", Biome::new),
            new TypedRegistry<>(Registries.WORLD_CLOCK, "registry/world_clock", WorldClock::new),
            new TypedRegistry<>(Registries.CHAT_TYPE, "registry/chat_type", ChatType::new),
            new TypedRegistry<>(Registries.DAMAGE_TYPE, "registry/damage_type", DamageType::new),
            new TypedRegistry<>(Registries.ENCHANTMENT, "registry/enchantment", Enchantment::new),
            new TypedRegistry<>(
                    Registries.DATA_COMPONENT_PREDICATE_TYPE,
                    "registry/data_component_predicate_type",
                    DataComponentPredicateType::new),
            new TypedRegistry<>(Registries.TRIM_MATERIAL, "registry/trim_material", TrimMaterial::new),
            new TypedRegistry<>(Registries.TRIM_PATTERN, "registry/trim_pattern", TrimPattern::new),
            new TypedRegistry<>(Registries.INSTRUMENT, "registry/instrument", Instrument::new),
            new TypedRegistry<>(Registries.JUKEBOX_SONG, "registry/jukebox_song", JukeboxSong::new),
            new TypedRegistry<>(Registries.BANNER_PATTERN, "registry/banner_pattern", BannerPattern::new),
            new TypedRegistry<>(
                    Registries.DECORATED_POT_PATTERN, "registry/decorated_pot_pattern", DecoratedPotPattern::new),
            new TypedRegistry<>(Registries.BLOCK_TRANSFORMER, "registry/block_transformer", BlockTransformer::new),
            new TypedRegistry<>(Registries.PAINTING_VARIANT, "registry/painting_variant", PaintingVariant::new),
            new TypedRegistry<>(Registries.WOLF_VARIANT, "registry/wolf_variant", WolfVariant::new),
            new TypedRegistry<>(Registries.WOLF_SOUND_VARIANT, "registry/wolf_sound_variant", WolfSoundVariant::new),
            new TypedRegistry<>(Registries.CAT_VARIANT, "registry/cat_variant", CatVariant::new),
            new TypedRegistry<>(Registries.CAT_SOUND_VARIANT, "registry/cat_sound_variant", CatSoundVariant::new),
            new TypedRegistry<>(Registries.FROG_VARIANT, "registry/frog_variant", FrogVariant::new),
            new TypedRegistry<>(Registries.PIG_VARIANT, "registry/pig_variant", PigVariant::new),
            new TypedRegistry<>(Registries.PIG_SOUND_VARIANT, "registry/pig_sound_variant", PigSoundVariant::new),
            new TypedRegistry<>(Registries.COW_VARIANT, "registry/cow_variant", CowVariant::new),
            new TypedRegistry<>(Registries.COW_SOUND_VARIANT, "registry/cow_sound_variant", CowSoundVariant::new),
            new TypedRegistry<>(Registries.CHICKEN_VARIANT, "registry/chicken_variant", ChickenVariant::new),
            new TypedRegistry<>(
                    Registries.CHICKEN_SOUND_VARIANT, "registry/chicken_sound_variant", ChickenSoundVariant::new),
            new TypedRegistry<>(
                    Registries.ZOMBIE_NAUTILUS_VARIANT,
                    "registry/zombie_nautilus_variant",
                    ZombieNautilusVariant::new));

    public List<RegistryEntries<?>> entries(TableLibrary library) {
        List<RegistryEntries<?>> entries = new ArrayList<>(all.size());
        for (TypedRegistry<?> registry : all) {
            entries.add(registry.entries(library));
        }
        return List.copyOf(entries);
    }
}
