/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.use.stack;

import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.tag.TagKey;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.item.ItemType;

import java.util.Map;

// Animal.isFood, a tag named after the mob or after the one it shares its food with
final class MobFood {
    private static final Map<EntityType, String> SHARED = Map.of(
            EntityType.DONKEY,
            "horse_food",
            EntityType.MULE,
            "horse_food",
            EntityType.SKELETON_HORSE,
            "horse_food",
            EntityType.ZOMBIE_NAUTILUS,
            "nautilus_food",
            EntityType.PARROT,
            "parrot_poisonous_food",
            new EntityType(Identifier.withDefaultNamespace("dolphin")),
            "fishes");

    private final ProtocolUser user;

    MobFood(ProtocolUser user) {
        this.user = user;
    }

    boolean eats(EntityType mob, ItemType item) {
        String tag = SHARED.getOrDefault(mob, mob.identifier().path() + "_food");
        return user.data()
                .registry(Registries.ITEM)
                .tag(new TagKey<>(Identifier.withDefaultNamespace(tag)))
                .contains(item);
    }
}
