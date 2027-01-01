package ac.rook.generator.extractor.entity.data;

import ac.rook.generator.extracted.entity.data.DataField;
import ac.rook.generator.extractor.standin.reflect.Fields;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class DataFields {
    private final Serializers serializers;

    public DataFields(Serializers serializers) {
        this.serializers = serializers;
    }

    public List<DataField> of(Entity entity) {
        Object items = Fields.get(entity.getEntityData(), SynchedEntityData.class, "itemsById");
        List<DataField> fields = new ArrayList<>();
        for (SynchedEntityData.DataItem<?> item : (SynchedEntityData.DataItem<?>[]) Objects.requireNonNull(items)) {
            EntityDataAccessor<?> accessor = item.getAccessor();
            fields.add(new DataField(
                    accessor.id(), serializers.name(accessor.serializer()), name(entity.getClass(), accessor)));
        }
        return fields;
    }

    private static String name(Class<?> entity, EntityDataAccessor<?> accessor) {
        for (Class<?> owner = entity; owner != null; owner = owner.getSuperclass()) {
            for (Field field : owner.getDeclaredFields()) {
                if (field.getType() == EntityDataAccessor.class
                        && Fields.get(null, owner, field.getName()) == accessor) {
                    String nested =
                            owner.getName().substring(owner.getPackageName().length() + 1);
                    return nested.replace('$', '.') + "." + field.getName();
                }
            }
        }
        throw new IllegalStateException("No field of " + entity.getName() + " holds " + accessor);
    }
}
