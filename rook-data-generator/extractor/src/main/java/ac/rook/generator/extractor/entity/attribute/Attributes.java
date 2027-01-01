package ac.rook.generator.extractor.entity.attribute;

import ac.rook.generator.extracted.entity.attribute.AttributeBase;
import ac.rook.generator.extracted.entity.attribute.AttributeRange;
import ac.rook.generator.extractor.game.Names;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;

import java.util.List;
import java.util.Optional;

public final class Attributes {

    public List<AttributeRange> ranges() {
        return BuiltInRegistries.ATTRIBUTE.stream().map(Attributes::range).toList();
    }

    @SuppressWarnings("unchecked")
    public Optional<List<AttributeBase>> of(EntityType<?> type) {
        if (!DefaultAttributes.hasSupplier(type)) {
            return Optional.empty();
        }
        AttributeSupplier supplier = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type);
        return Optional.of(BuiltInRegistries.ATTRIBUTE
                .listElements()
                .filter(supplier::hasAttribute)
                .map(attribute -> new AttributeBase(Names.of(attribute.key()), supplier.getBaseValue(attribute)))
                .toList());
    }

    private static AttributeRange range(Attribute attribute) {
        return new AttributeRange(
                Names.of(BuiltInRegistries.ATTRIBUTE, attribute),
                attribute.getDefaultValue(),
                attribute.sanitizeValue(Double.NEGATIVE_INFINITY),
                attribute.sanitizeValue(Double.POSITIVE_INFINITY),
                attribute.isClientSyncable());
    }
}
