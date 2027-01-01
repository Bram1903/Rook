package ac.rook.generator.writer.pool.block;

import ac.rook.generator.extracted.block.Box;
import ac.rook.generator.extracted.block.ExtractedFluid;
import ac.rook.generator.extracted.block.ExtractedState;
import ac.rook.generator.writer.pool.Pool;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class StatePools {
    private final Pool<String> names;

    @Getter
    private final Pool<Box> boxes = new Pool<>();

    @Getter
    private final Pool<List<Integer>> shapes = new Pool<>();

    @Getter
    private final Pool<Float> hardness = new Pool<>();

    @Getter
    private final Pool<PooledFluid> fluids = new Pool<>();

    @Getter
    private final Pool<List<Integer>> hardnessLists = new Pool<>();

    @Getter
    private final Pool<List<Integer>> flagLists = new Pool<>();

    @Getter
    private final Pool<List<Integer>> shapeLists = new Pool<>();

    @Getter
    private final Pool<List<Integer>> fluidLists = new Pool<>();

    StatePools(Pool<String> names) {
        this.names = names;
    }

    PooledStates add(List<ExtractedState> states) {
        List<Integer> hardnessByState = new ArrayList<>();
        List<Integer> flagsByState = new ArrayList<>();
        List<Integer> collisionByState = new ArrayList<>();
        List<Integer> outlineByState = new ArrayList<>();
        List<Integer> fluidByState = new ArrayList<>();
        for (ExtractedState state : states) {
            hardnessByState.add(hardness.add(state.hardness()));
            flagsByState.add(FlagBits.of(state.flags()));
            collisionByState.add(addShape(state.collision()));
            outlineByState.add(addShape(state.outline()));
            fluidByState.add(add(state.fluid()));
        }
        return new PooledStates(
                hardnessLists.add(hardnessByState),
                flagLists.add(flagsByState),
                shapeLists.add(collisionByState),
                shapeLists.add(outlineByState),
                fluidLists.add(fluidByState));
    }

    // a shape by its number, and -1 for one that depends on more than the state
    private int addShape(@Nullable List<Box> shape) {
        return shape == null ? -1 : shapes.add(shape.stream().map(boxes::add).toList());
    }

    private int add(ExtractedFluid fluid) {
        return fluids.add(new PooledFluid(
                names.add(fluid.type()), FlagBits.of(fluid), fluid.amount(), fluid.ownHeight(), fluid.drag()));
    }
}
