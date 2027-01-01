package ac.rook.generator.extracted.block;

public record StateFlags(
        boolean air, boolean replaceable, boolean requiresCorrectTool, boolean blocksMotion, boolean holdsFluid) {}
