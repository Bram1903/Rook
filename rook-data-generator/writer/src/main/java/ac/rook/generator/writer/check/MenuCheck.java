package ac.rook.generator.writer.check;

import ac.rook.generator.extracted.menu.ExtractedMenus;
import ac.rook.protocol.data.ProtocolTables;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.inventory.MenuLayout;
import ac.rook.protocol.world.inventory.MenuType;

import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

record MenuCheck(Expect expect, ProtocolTables read) {

    void check(ExtractedMenus menus) {
        expect.equal("the inventory menu", menus.inventoryMenu(), slots(read.inventoryMenuLayout()));
        menus.menus().forEach((menu, slots) -> {
            MenuLayout layout = read.menuLayout(new MenuType(Identifier.parse(menu)));
            expect.equal("the menu " + menu, slots, slots(Objects.requireNonNull(layout)));
        });
    }

    private static List<Integer> slots(MenuLayout layout) {
        return IntStream.range(0, layout.size())
                .mapToObj(layout::inventoryIndex)
                .toList();
    }
}
