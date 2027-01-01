/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.saved;

import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.LongTag;
import ac.rook.protocol.nbt.tag.NumericTag;
import ac.rook.protocol.nbt.tag.StringTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.item.component.value.container.SeededContainerLoot;
import org.jspecify.annotations.Nullable;

// the loot table and its seed, saved as a compound that leaves out a seed of 0
public final class ContainerLootFormat implements SavedFormat<SeededContainerLoot> {
    private static final String LOOT_TABLE = "loot_table";
    private static final String SEED = "seed";

    @Override
    public @Nullable SeededContainerLoot read(@Nullable Tag tag) {
        if (!(tag instanceof CompoundTag compound) || !(compound.get(LOOT_TABLE) instanceof StringTag(String table))) {
            return null;
        }
        Tag seed = compound.get(SEED);
        if (seed != null && !(seed instanceof NumericTag)) {
            return null;
        }
        return new SeededContainerLoot(
                Identifier.parse(table), seed instanceof NumericTag number ? number.longValue() : 0);
    }

    @Override
    public Tag write(SeededContainerLoot value) {
        CompoundTag.Builder compound = CompoundTag.builder()
                .put(LOOT_TABLE, new StringTag(value.lootTable().toString()));
        if (value.seed() != 0) {
            compound.put(SEED, new LongTag(value.seed()));
        }
        return compound.build();
    }
}
