package ac.rook.generator.writer.check;

import ac.rook.generator.extracted.item.ComponentValue;
import ac.rook.generator.extracted.item.ExtractedItem;
import ac.rook.protocol.data.ProtocolTables;
import ac.rook.protocol.data.Table;
import ac.rook.protocol.world.item.component.defaults.ComponentTables;
import ac.rook.protocol.world.item.component.defaults.ItemDefaults;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

record ItemCheck(Expect expect, ProtocolTables read) {

    void check(List<ExtractedItem> items) {
        ComponentTables components = read.components();
        Table types = components.ids().table();
        ItemDefaults defaults = components.defaults();
        for (int id = 0; id < items.size(); id++) {
            Set<String> readTypes = new HashSet<>();
            for (int value : defaults.values(id)) {
                readTypes.add(types.entry(defaults.pool().component(value)));
            }
            Set<String> extracted = items.get(id).components().stream()
                    .map(ComponentValue::component)
                    .collect(Collectors.toSet());
            expect.equal("the components of " + items.get(id).name(), extracted, readTypes);
        }
    }
}
