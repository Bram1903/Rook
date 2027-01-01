package ac.rook.generator.extracted.registry;

import java.util.Set;

// what rook-protocol reads, so no other registry is taken from the game
public final class NeededRegistries {
    public static final Set<String> NAMED = Set.of(
            "attribute",
            "banner_pattern",
            "block",
            "block_entity_type",
            "block_transformer",
            "cat_sound_variant",
            "cat_variant",
            "chat_type",
            "chicken_sound_variant",
            "chicken_variant",
            "cow_sound_variant",
            "cow_variant",
            "damage_type",
            "data_component_predicate_type",
            "data_component_type",
            "decorated_pot_pattern",
            "dimension_type",
            "enchantment",
            "entity_type",
            "fluid",
            "frog_variant",
            "instrument",
            "item",
            "jukebox_song",
            "map_decoration_type",
            "menu",
            "mob_effect",
            "painting_variant",
            "particle_type",
            "pig_sound_variant",
            "pig_variant",
            "potion",
            "sound_event",
            "trim_material",
            "trim_pattern",
            "villager_profession",
            "villager_type",
            "wolf_sound_variant",
            "wolf_variant",
            "world_clock",
            "worldgen/biome",
            "zombie_nautilus_variant");

    public static final Set<String> DEFINED =
            Set.of("dimension_type", "instrument", "painting_variant", "worldgen/biome");

    private NeededRegistries() {}
}
