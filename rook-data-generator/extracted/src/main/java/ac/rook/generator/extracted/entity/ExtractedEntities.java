package ac.rook.generator.extracted.entity;

import ac.rook.generator.extracted.entity.attribute.AttributeRange;
import ac.rook.generator.extracted.entity.attribute.EntityAttributes;
import ac.rook.generator.extracted.entity.data.EntityFields;
import ac.rook.generator.extracted.entity.dimensions.EntityDimensions;

import java.util.List;

public record ExtractedEntities(
        List<AttributeRange> attributes,
        List<EntityAttributes> attributesByType,
        List<String> serializers,
        List<EntityFields> fieldsByType,
        List<EntityDimensions> dimensionsByType) {}
