package ac.rook.generator.writer.name;

import ac.rook.generator.extracted.entity.ExtractedEntities;
import ac.rook.generator.extracted.entity.attribute.AttributeBase;
import ac.rook.generator.extracted.entity.attribute.AttributeRange;
import ac.rook.generator.extracted.entity.attribute.EntityAttributes;
import ac.rook.generator.extracted.entity.data.DataField;
import ac.rook.generator.extracted.entity.data.EntityFields;
import ac.rook.generator.extracted.entity.dimensions.EntityDimensions;

final class EntityRenamer {
    private static final String TYPES = "registry/entity_type";
    private static final String ATTRIBUTES = "registry/attribute";
    private static final String SERIALIZERS = "entity_data/serializer";
    private static final String FIELDS = "entity_data/field";

    private final ReleaseNames names;

    EntityRenamer(ReleaseNames names) {
        this.names = names;
    }

    ExtractedEntities rename(ExtractedEntities entities) {
        return new ExtractedEntities(
                entities.attributes().stream().map(this::rename).toList(),
                entities.attributesByType().stream().map(this::rename).toList(),
                entities.serializers().stream()
                        .map(serializer -> names.newest(SERIALIZERS, serializer))
                        .toList(),
                entities.fieldsByType().stream().map(this::rename).toList(),
                entities.dimensionsByType().stream().map(this::rename).toList());
    }

    private AttributeRange rename(AttributeRange range) {
        return new AttributeRange(
                names.newest(ATTRIBUTES, range.attribute()),
                range.defaultValue(),
                range.minValue(),
                range.maxValue(),
                range.sentToClient());
    }

    private EntityAttributes rename(EntityAttributes entity) {
        return new EntityAttributes(
                names.newest(TYPES, entity.entityType()),
                entity.bases().stream()
                        .map(base -> new AttributeBase(names.newest(ATTRIBUTES, base.attribute()), base.base()))
                        .toList());
    }

    private EntityFields rename(EntityFields entity) {
        return new EntityFields(
                names.newest(TYPES, entity.entityType()),
                entity.fields().stream()
                        .map(field -> new DataField(
                                field.index(),
                                names.newest(SERIALIZERS, field.serializer()),
                                names.newest(FIELDS, field.name())))
                        .toList());
    }

    private EntityDimensions rename(EntityDimensions entity) {
        return new EntityDimensions(
                names.newest(TYPES, entity.entityType()), entity.kind(), entity.adult(), entity.baby());
    }
}
