/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.saved;

import ac.rook.protocol.nbt.tag.ListTag;
import ac.rook.protocol.nbt.tag.StringTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class RecipesFormat implements SavedFormat<List<Identifier>> {

    @Override
    public @Nullable List<Identifier> read(@Nullable Tag tag) {
        if (!(tag instanceof ListTag(List<Tag> elements))) {
            return null;
        }
        List<Identifier> recipes = new ArrayList<>(elements.size());
        for (Tag element : elements) {
            if (!(element instanceof StringTag(String name))) {
                return null;
            }
            recipes.add(Identifier.parse(name));
        }
        return List.copyOf(recipes);
    }

    @Override
    public Tag write(List<Identifier> value) {
        List<Tag> names = new ArrayList<>(value.size());
        for (Identifier recipe : value) {
            names.add(new StringTag(recipe.toString()));
        }
        return new ListTag(names);
    }
}
