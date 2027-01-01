package ac.rook.generator.extracted.block;

public record ExtractedFluid(
        String type, boolean empty, boolean source, boolean falling, int amount, float ownHeight, float drag) {}
