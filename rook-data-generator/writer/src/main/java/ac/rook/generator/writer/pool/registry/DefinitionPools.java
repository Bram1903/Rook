package ac.rook.generator.writer.pool.registry;

import ac.rook.generator.extracted.Bytes;
import ac.rook.generator.writer.pool.Pool;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;

public final class DefinitionPools {
    private final TablePools tables;

    @Getter
    private final Pool<Bytes> definitions = new Pool<>();

    public DefinitionPools(TablePools tables) {
        this.tables = tables;
    }

    public List<PooledTable> add(SortedMap<String, List<Bytes>> added) {
        List<PooledTable> pooled = new ArrayList<>();
        added.forEach((table, byId) -> pooled.add(new PooledTable(
                tables.tables().numberOf(table),
                byId.stream().map(definitions::add).toList())));
        return pooled;
    }
}
