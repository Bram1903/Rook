/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.inventory;

import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.data.file.FileFormat;
import ac.rook.protocol.data.run.RunReader;
import ac.rook.protocol.registry.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MenusPool {

    public MenuLists read(byte[] bytes, String[] names) {
        ByteReader reader = new ByteReader(bytes, "menus.pool");
        FileFormat.MENUS_POOL.readFrom(reader);
        RunReader runs = new RunReader(reader);
        int inventorySize = reader.readVarInt();
        if (inventorySize < 0) {
            throw reader.malformed("has an inventory of " + inventorySize + " stacks");
        }
        List<MenuLayout> layouts = new ArrayList<>();
        for (int layout = reader.readCount(); layout > 0; layout--) {
            int[] inventoryIndexes = runs.read(inventorySize);
            try {
                layouts.add(new MenuLayout(inventoryIndexes));
            } catch (IllegalArgumentException exception) {
                throw reader.malformed("has a rejected menu layout", exception);
            }
        }
        List<Map<MenuType, MenuLayout>> lists = new ArrayList<>();
        for (int list = reader.readCount(); list > 0; list--) {
            Map<MenuType, MenuLayout> byType = new HashMap<>();
            for (int menu = reader.readCount(); menu > 0; menu--) {
                MenuType type = new MenuType(Identifier.parse(names[reader.readReference(names.length)]));
                if (byType.put(type, layouts.get(reader.readReference(layouts.size()))) != null) {
                    throw reader.malformed("gives the menu type " + type + " two layouts");
                }
            }
            lists.add(Map.copyOf(byType));
        }
        reader.requireEnd();
        return new MenuLists(layouts, lists);
    }
}
