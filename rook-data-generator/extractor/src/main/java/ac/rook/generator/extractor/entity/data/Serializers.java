package ac.rook.generator.extractor.entity.data;

import ac.rook.generator.extractor.standin.reflect.Fields;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

// a serializer has no name but that of its constant
public final class Serializers {
    private final Map<Object, String> names = new IdentityHashMap<>();

    public Serializers() {
        for (Field field : EntityDataSerializers.class.getDeclaredFields()) {
            if (EntityDataSerializer.class.isAssignableFrom(field.getType())) {
                names.put(Fields.get(null, EntityDataSerializers.class, field.getName()), field.getName());
            }
        }
    }

    public List<String> byId() {
        List<String> byId = new ArrayList<>();
        EntityDataSerializer<?> serializer = EntityDataSerializers.getSerializer(0);
        while (serializer != null) {
            byId.add(name(serializer));
            serializer = EntityDataSerializers.getSerializer(byId.size());
        }
        return byId;
    }

    String name(EntityDataSerializer<?> serializer) {
        return Objects.requireNonNull(names.get(serializer), "A serializer of no constant");
    }
}
