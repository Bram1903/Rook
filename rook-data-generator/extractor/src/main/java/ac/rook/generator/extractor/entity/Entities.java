package ac.rook.generator.extractor.entity;

import ac.rook.generator.extracted.entity.ExtractedEntities;
import ac.rook.generator.extracted.entity.attribute.EntityAttributes;
import ac.rook.generator.extracted.entity.data.EntityFields;
import ac.rook.generator.extracted.entity.dimensions.EntityDimensions;
import ac.rook.generator.extractor.entity.attribute.Attributes;
import ac.rook.generator.extractor.entity.data.DataFields;
import ac.rook.generator.extractor.entity.data.Serializers;
import ac.rook.generator.extractor.entity.dimensions.Dimensions;
import ac.rook.generator.extractor.game.Names;
import ac.rook.generator.extractor.standin.StandInPlayer;
import ac.rook.generator.extractor.standin.reflect.Fields;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class Entities {
    private final Level level;

    public Entities(Level level) {
        this.level = level;
    }

    public ExtractedEntities extract() {
        Attributes attributes = new Attributes();
        Serializers serializers = new Serializers();
        List<EntityAttributes> attributesByType = new ArrayList<>();
        List<EntityFields> fieldsByType = new ArrayList<>();
        List<EntityDimensions> dimensionsByType = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            String name = Names.of(BuiltInRegistries.ENTITY_TYPE, type);
            attributes.of(type).ifPresent(bases -> attributesByType.add(new EntityAttributes(name, bases)));
            fieldsByType.add(new EntityFields(name, new DataFields(serializers).of(make(name, type))));
            dimensionsByType.add(new Dimensions(name).of(make(name, type), make(name, type)));
        }
        return new ExtractedEntities(
                attributes.ranges(), attributesByType, serializers.byId(), fieldsByType, dimensionsByType);
    }

    // EntityType.create first checks what may spawn, and the type of a player makes nothing
    @SuppressWarnings("unchecked")
    private Entity make(String name, EntityType<?> type) {
        if (name.equals("player")) {
            return new StandInPlayer(level);
        }
        EntityType.EntityFactory<Entity> factory = (EntityType.EntityFactory<Entity>)
                Objects.requireNonNull(Fields.get(type, EntityType.class, "factory"));
        return Objects.requireNonNull(factory.create((EntityType<Entity>) type, level), () -> name + " is not made");
    }
}
