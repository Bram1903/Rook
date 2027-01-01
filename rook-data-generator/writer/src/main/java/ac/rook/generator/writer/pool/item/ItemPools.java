package ac.rook.generator.writer.pool.item;

import ac.rook.generator.extracted.item.ComponentValue;
import ac.rook.generator.extracted.item.ExtractedItem;
import ac.rook.generator.writer.pool.Pool;
import ac.rook.generator.writer.pool.registry.TablePools;
import lombok.Getter;

import java.util.Comparator;
import java.util.List;

public final class ItemPools {
    private final TablePools tables;

    @Getter
    private final Pool<PooledComponent> components = new Pool<>();

    @Getter
    private final Pool<List<Integer>> componentLists = new Pool<>();

    public ItemPools(TablePools tables) {
        this.tables = tables;
    }

    public List<Integer> add(List<ExtractedItem> items) {
        return items.stream()
                .map(item -> item.components().stream()
                        .sorted(Comparator.comparing(ComponentValue::component))
                        .map(this::add)
                        .toList())
                .map(componentLists::add)
                .toList();
    }

    private int add(ComponentValue component) {
        Pool<String> types = tables.entries("registry/data_component_type");
        return components.add(new PooledComponent(types.numberOf(component.component()), component.value()));
    }
}
