package ac.rook.generator.writer.pool.entity;

import ac.rook.generator.extracted.entity.ExtractedEntities;
import ac.rook.generator.extracted.entity.attribute.AttributeBase;
import ac.rook.generator.extracted.entity.attribute.AttributeRange;
import ac.rook.generator.extracted.entity.attribute.EntityAttributes;
import ac.rook.generator.writer.pool.Pool;
import lombok.Getter;

import java.util.Comparator;
import java.util.List;

public final class AttributePools {
    private final Pool<String> names;

    @Getter
    private final Pool<PooledRange> ranges = new Pool<>();

    @Getter
    private final Pool<List<Integer>> rangeLists = new Pool<>();

    @Getter
    private final Pool<PooledBase> bases = new Pool<>();

    @Getter
    private final Pool<List<Integer>> baseLists = new Pool<>();

    @Getter
    private final Pool<List<NumberedType>> entityLists = new Pool<>();

    public AttributePools(Pool<String> names) {
        this.names = names;
    }

    public PooledAttributes add(ExtractedEntities entities) {
        List<Integer> rangeList = entities.attributes().stream()
                .sorted(Comparator.comparing(AttributeRange::attribute))
                .map(this::add)
                .toList();
        List<NumberedType> entityList = entities.attributesByType().stream()
                .sorted(Comparator.comparing(EntityAttributes::entityType))
                .map(entity -> new NumberedType(names.add(entity.entityType()), add(entity.bases())))
                .toList();
        return new PooledAttributes(rangeLists.add(rangeList), entityLists.add(entityList));
    }

    private int add(AttributeRange range) {
        return ranges.add(new PooledRange(
                names.add(range.attribute()),
                range.defaultValue(),
                range.minValue(),
                range.maxValue(),
                range.sentToClient()));
    }

    private int add(List<AttributeBase> added) {
        return baseLists.add(added.stream()
                .sorted(Comparator.comparing(AttributeBase::attribute))
                .map(base -> bases.add(new PooledBase(names.add(base.attribute()), base.base())))
                .toList());
    }
}
