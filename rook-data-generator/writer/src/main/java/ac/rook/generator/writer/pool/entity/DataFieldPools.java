package ac.rook.generator.writer.pool.entity;

import ac.rook.generator.extracted.entity.data.DataField;
import ac.rook.generator.extracted.entity.data.EntityFields;
import ac.rook.generator.writer.pool.Pool;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class DataFieldPools {
    private final Pool<String> names;

    @Getter
    private final Pool<PooledField> fields = new Pool<>();

    @Getter
    private final Pool<List<Integer>> fieldLists = new Pool<>();

    @Getter
    private final Pool<List<NumberedType>> entityLists = new Pool<>();

    public DataFieldPools(Pool<String> names) {
        this.names = names;
    }

    public int add(List<EntityFields> entities) {
        List<NumberedType> entityList = new ArrayList<>();
        for (EntityFields entity : entities.stream()
                .sorted(Comparator.comparing(EntityFields::entityType))
                .toList()) {
            List<Integer> list = entity.fields().stream()
                    .sorted(Comparator.comparingInt(DataField::index))
                    .map(this::add)
                    .toList();
            entityList.add(new NumberedType(names.add(entity.entityType()), fieldLists.add(list)));
        }
        return entityLists.add(entityList);
    }

    private int add(DataField field) {
        return fields.add(new PooledField(names.add(field.name()), field.index(), names.add(field.serializer())));
    }
}
