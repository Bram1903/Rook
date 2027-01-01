package ac.rook.generator.writer.check;

import ac.rook.generator.extracted.entity.ExtractedEntities;
import ac.rook.generator.extracted.entity.attribute.AttributeBase;
import ac.rook.generator.extracted.entity.attribute.EntityAttributes;
import ac.rook.generator.extracted.entity.data.DataField;
import ac.rook.generator.extracted.entity.data.EntityFields;
import ac.rook.generator.extracted.entity.dimensions.EntityDimensions;
import ac.rook.generator.extracted.entity.dimensions.EntityKind;
import ac.rook.generator.extracted.entity.dimensions.PoseDimensions;
import ac.rook.protocol.data.ProtocolTables;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.TypeDimensions;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;

record EntityCheck(Expect expect, ProtocolTables read) {

    void check(ExtractedEntities entities) {
        entities.attributesByType().forEach(this::check);
        entities.fieldsByType().forEach(this::check);
        entities.dimensionsByType().forEach(this::check);
    }

    private void check(EntityAttributes entity) {
        for (AttributeBase base : entity.bases()) {
            expect.equal(
                    base.attribute() + " of " + entity.entityType(),
                    base.base(),
                    read.defaultAttributes()
                            .value(type(entity.entityType()), new Attribute(Identifier.parse(base.attribute()))));
        }
    }

    private void check(EntityFields entity) {
        for (DataField field : entity.fields()) {
            expect.equal(
                    "the serializer of " + field.name(),
                    field.serializer(),
                    read.entityData().serializerOfField().get(field.name()));
        }
    }

    private void check(EntityDimensions entity) {
        TypeDimensions type = Objects.requireNonNull(read.entityDimensions().type(type(entity.entityType())));
        expect.equal(
                "the kind of " + entity.entityType(),
                entity.kind(),
                new EntityKind(type.living(), type.animal(), type.updateInterval()));
        expect.equal("the baby of " + entity.entityType(), entity.baby() != null, type.baby() != null);
        check(entity.entityType(), entity.adult(), type.adult());
        if (entity.baby() != null) {
            check("a baby " + entity.entityType(), entity.baby(), Objects.requireNonNull(type.baby()));
        }
    }

    private void check(
            String subject,
            SortedMap<String, PoseDimensions> extracted,
            Map<Pose, ac.rook.protocol.world.entity.dimensions.EntityDimensions> byPose) {
        Map<String, List<Object>> sizes = new HashMap<>();
        extracted.forEach(
                (pose, size) -> sizes.put(pose, List.of(size.width(), size.height(), size.eyeHeight(), size.fixed())));
        Map<String, List<Object>> readSizes = new HashMap<>();
        byPose.forEach((pose, size) ->
                readSizes.put(pose.name(), List.of(size.width(), size.height(), size.eyeHeight(), size.fixed())));
        expect.equal("the dimensions of " + subject, sizes, readSizes);
    }

    private static EntityType type(String name) {
        return new EntityType(Identifier.parse(name));
    }
}
