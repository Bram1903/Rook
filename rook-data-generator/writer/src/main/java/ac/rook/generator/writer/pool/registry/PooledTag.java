package ac.rook.generator.writer.pool.registry;

import java.util.List;

public record PooledTag(int table, int name, List<Integer> members) {}
