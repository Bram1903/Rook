package ac.rook.generator.extracted.block;

import org.jspecify.annotations.Nullable;

import java.util.List;

public record ExtractedBlock(
        String name,
        List<BlockProperty> properties,
        int defaultState,
        BlockFactors factors,
        @Nullable ShapeOffset offset,
        List<ExtractedState> states) {

    public ExtractedBlock withName(String newName) {
        return new ExtractedBlock(newName, properties, defaultState, factors, offset, states);
    }
}
