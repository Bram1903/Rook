/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.use;

import ac.rook.core.player.replica.movement.input.Keys;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.prediction.PredictedChange;
import ac.rook.core.world.change.prediction.Predictions;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.input.Input;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

// ScaffoldingBlockItem.updatePlacementContext
final class ScaffoldingReach {

    private static final Set<BlockType> SCAFFOLDING = Set.of(BlockType.SCAFFOLDING);
    private static final int MAX_HORIZONTAL = 7;
    private static final int MAX_VERTICAL = 384; // DimensionTypes, the height of the overworld
    private static final Direction[] BY_YAW = {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};

    private final PacketWorld world;
    private final Keys keys;
    private final Predictions predictions;
    private final List<Extension> byLook = new ArrayList<>();

    ScaffoldingReach(PacketWorld world, Keys keys) {
        this.world = world;
        this.keys = keys;
        this.predictions = world.predictions();
    }

    void useItemOn(UseItemOn packet, BlockSummary scaffolding) {
        BlockHitResult hit = packet.hitResult();
        BlockPosition clicked = hit.position();
        extend(clicked, hit, packet.sequence(), scaffolding);
        if (!isScaffolding(blockAt(clicked)).isTrue()) {
            extend(clicked.relative(hit.direction()), hit, packet.sequence(), scaffolding);
        }
    }

    private void extend(BlockPosition from, BlockHitResult hit, int sequence, BlockSummary scaffolding) {
        if (isScaffolding(blockAt(from)).isFalse()) {
            return;
        }
        TriState sneaking = keys.down(Input::shift);
        Direction face = hit.direction();
        if (sneaking.canBeTrue()) {
            predict(reach(from, hit.inside() ? face.opposite() : face, scaffolding), sequence);
        }
        if (sneaking.isTrue()) {
            return;
        }
        if (face != Direction.UP) {
            predict(reach(from, Direction.UP, scaffolding), sequence);
            return;
        }
        for (Direction direction : BY_YAW) {
            PredictedChange change = reach(from, direction, scaffolding);
            if (change != null) {
                predict(change, sequence);
                byLook.add(new Extension(sequence, direction, change));
            }
        }
    }

    // the look of a click is sent behind it
    void look(int sequence, float yaw) {
        Direction facing = BY_YAW[(int) Math.floor(yaw / 90.0 + 0.5) & 3]; // Direction.fromYRot
        for (Extension extension : byLook) {
            if (extension.sequence() == sequence && extension.direction() != facing) {
                predictions.withdraw(sequence, extension.change());
            }
        }
    }

    void tickEnd() {
        byLook.clear();
    }

    private void predict(@Nullable PredictedChange change, int sequence) {
        if (change != null) {
            predictions.predict(change.cells().inflate(1.0), sequence, change);
        }
    }

    private @Nullable PredictedChange reach(BlockPosition from, Direction direction, BlockSummary scaffolding) {
        int max = direction.axis() == Axis.Y ? MAX_VERTICAL : MAX_HORIZONTAL;
        int nearest = 0;
        int farthest = 0;
        for (int steps = 1; steps <= max; steps++) {
            PossibleBlock block = blockAt(along(from, direction, steps));
            TriState scaffolded = isScaffolding(block);
            if (!scaffolded.isTrue() && UsePlacement.mayBeReplaced(block)) {
                nearest = nearest == 0 ? steps : nearest;
                farthest = steps;
            }
            if (scaffolded.isFalse()) {
                break;
            }
        }
        if (nearest == 0) {
            return null;
        }
        Box cells = UsePlacement.cell(along(from, direction, nearest))
                .minmax(UsePlacement.cell(along(from, direction, farthest)));
        return PredictedChange.at(cells, cells, List.of(scaffolding));
    }

    private static BlockPosition along(BlockPosition from, Direction direction, int steps) {
        return new BlockPosition(
                from.x() + direction.stepX() * steps,
                from.y() + direction.stepY() * steps,
                from.z() + direction.stepZ() * steps);
    }

    private PossibleBlock blockAt(BlockPosition at) {
        return world.block(at.x(), at.y(), at.z());
    }

    private static TriState isScaffolding(PossibleBlock block) {
        return block.isOneOf(SCAFFOLDING);
    }

    private record Extension(int sequence, Direction direction, PredictedChange change) {}
}
