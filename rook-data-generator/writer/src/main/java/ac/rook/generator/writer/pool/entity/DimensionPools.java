package ac.rook.generator.writer.pool.entity;

import ac.rook.generator.extracted.entity.dimensions.AttachmentPoints;
import ac.rook.generator.extracted.entity.dimensions.EntityDimensions;
import ac.rook.generator.extracted.entity.dimensions.PoseDimensions;
import ac.rook.generator.writer.pool.Pool;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;

public final class DimensionPools {
    private final Pool<String> names;

    @Getter
    private final Pool<Integer> poses = new Pool<>();

    @Getter
    private final Pool<AttachmentPoints> attachments = new Pool<>();

    @Getter
    private final Pool<PoseDimensions> dimensions = new Pool<>();

    @Getter
    private final Pool<Map<Integer, Integer>> dimensionsByPose = new Pool<>();

    @Getter
    private final Pool<PooledSizes> sizes = new Pool<>();

    @Getter
    private final Pool<List<NumberedType>> entityLists = new Pool<>();

    public DimensionPools(Pool<String> names) {
        this.names = names;
    }

    public int add(List<EntityDimensions> entities) {
        List<NumberedType> entityList = new ArrayList<>();
        for (EntityDimensions entity : entities.stream()
                .sorted(Comparator.comparing(EntityDimensions::entityType))
                .toList()) {
            int adult = add(entity.adult());
            Integer baby = entity.baby() == null ? null : add(entity.baby());
            int size = sizes.add(new PooledSizes(entity.kind(), adult, baby));
            entityList.add(new NumberedType(names.add(entity.entityType()), size));
        }
        return entityLists.add(entityList);
    }

    private int add(SortedMap<String, PoseDimensions> byPose) {
        Map<Integer, Integer> pooled = new HashMap<>();
        byPose.forEach((pose, added) -> {
            attachments.add(added.attachments());
            pooled.put(poses.add(names.add(pose)), dimensions.add(added));
        });
        return dimensionsByPose.add(pooled);
    }
}
