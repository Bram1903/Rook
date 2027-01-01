package ac.rook.generator.writer.pool.registry;

import ac.rook.generator.writer.pool.Pool;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;

public final class TablePools {
    private final Pool<String> names;

    @Getter
    private final Pool<String> tables = new Pool<>();

    private final Map<String, Pool<String>> entries = new HashMap<>();

    public TablePools(Pool<String> names) {
        this.names = names;
    }

    public List<PooledTable> add(SortedMap<String, List<@Nullable String>> added) {
        List<PooledTable> pooled = new ArrayList<>();
        added.forEach((table, listed) -> {
            names.add(table);
            List<Integer> entryById = new ArrayList<>();
            Pool<String> pool = entries.computeIfAbsent(table, _ -> new Pool<>());
            for (String entry : listed) {
                if (entry != null) {
                    names.add(entry);
                }
                entryById.add(entry == null ? -1 : pool.add(entry));
            }
            pooled.add(new PooledTable(tables.add(table), entryById));
        });
        return pooled;
    }

    public Pool<String> entries(String table) {
        return Objects.requireNonNull(entries.get(table), () -> "No table " + table);
    }
}
