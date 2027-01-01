package ac.rook.generator.extracted.entity.attribute;

public record AttributeRange(
        String attribute, double defaultValue, double minValue, double maxValue, boolean sentToClient) {}
