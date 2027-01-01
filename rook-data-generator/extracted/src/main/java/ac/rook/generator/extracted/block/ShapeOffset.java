package ac.rook.generator.extracted.block;

// BlockBehaviour.OffsetType, which moves the shape of a flower or bamboo by where it stands
public record ShapeOffset(
        boolean vertical, float maxHorizontal, float maxVertical, boolean movesOutline, boolean movesCollision) {}
