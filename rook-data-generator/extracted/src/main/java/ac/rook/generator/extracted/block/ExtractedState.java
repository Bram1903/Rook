package ac.rook.generator.extracted.block;

import org.jspecify.annotations.Nullable;

import java.util.List;

// a shape is missing where it depends on the entity, as that of powder snow does
public record ExtractedState(
        float hardness,
        StateFlags flags,
        ExtractedFluid fluid,
        @Nullable List<Box> collision,
        @Nullable List<Box> outline) {}
