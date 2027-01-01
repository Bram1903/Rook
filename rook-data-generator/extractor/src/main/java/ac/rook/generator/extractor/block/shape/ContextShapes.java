package ac.rook.generator.extractor.block.shape;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

final class ContextShapes {

    private ContextShapes() {}

    static @Nullable List<AABB> only(Function<CollisionContext, VoxelShape> shape) {
        Set<List<AABB>> shapes = new HashSet<>();
        explore(shape, List.of(), shapes);
        return shapes.size() == 1 ? shapes.iterator().next() : null;
    }

    private static void explore(
            Function<CollisionContext, VoxelShape> shape, List<Boolean> values, Set<List<AABB>> shapes) {
        ScriptedContext context = new ScriptedContext(values);
        shapes.add(shape.apply(context).toAabbs());
        for (int question = values.size(); question < context.used(); question++) {
            List<Boolean> next = new ArrayList<>(values);
            while (next.size() < question) {
                next.add(false);
            }
            next.add(true);
            explore(shape, next, shapes);
        }
    }
}
