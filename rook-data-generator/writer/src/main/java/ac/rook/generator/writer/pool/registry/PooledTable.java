package ac.rook.generator.writer.pool.registry;

import java.util.List;

// a value for each id, and -1 for an id with none
public record PooledTable(int table, List<Integer> valueById) {}
