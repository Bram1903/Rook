/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.query;

import ac.rook.core.math.BlockRange;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.WorldSession;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.block.ReleaseBlocks;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.level.chunk.ChunkSection;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

// nine chunks of random blocks with a change between its pongs, a prediction and a moving piston among them, queried
// about random boxes
class RandomBoxesTest {

    private static final List<BlockType> TYPES = List.of(
            BlockType.AIR,
            BlockType.STONE,
            BlockType.WATER,
            BlockType.LADDER,
            BlockType.COBWEB,
            BlockType.SLIME_BLOCK,
            BlockType.OAK_STAIRS,
            BlockType.ICE,
            BlockType.NETHER_PORTAL,
            BlockType.OAK_TRAPDOOR,
            BlockType.PISTON);

    private final WorldSession world = new WorldSession(Release.V26_4);
    private final BlockKinds kinds =
            new BlockKinds(ReleaseBlocks.of(world.player().user().data()));

    // every box has the result of a loop over each of its blocks, block by block
    @Test
    void findsInRandomBoxesWhatALoopOverEveryBlockFinds() {
        Random random = new Random(3);
        for (int chunkX = -1; chunkX <= 1; chunkX++) {
            for (int chunkZ = -1; chunkZ <= 1; chunkZ++) {
                int x = chunkX;
                int z = chunkZ;
                world.confirmed(() -> world.chunk(x, z, sections -> fillRandomly(sections, random)));
            }
        }
        int[] change = world.serverTick(() -> world.block(3, 2, 3, BlockType.WATER));
        world.session().pong(change[0]);
        world.session().send(Play.Serverbound.USE_ITEM_ON, use -> {
            use.hand(InteractionHand.MAIN_HAND);
            use.hitResult(
                    BlockHitResult.of(new BlockPosition(-5, 10, 7), Direction.EAST, new Vector3f(1.0F, 0.5F, 0.5F)));
            use.sequence(1);
        });
        world.serverTick(() -> world.session().sendToClient(Play.Clientbound.BLOCK_EVENT, event -> {
            event.position(new BlockPosition(12, -40, -9));
            event.blockType(BlockType.PISTON);
        }));
        world.serverTick(() -> {
            for (int chunkZ = -1; chunkZ <= 1; chunkZ++) {
                int z = chunkZ;
                world.chunk(2, z, sections -> fillRandomly(sections, random));
            }
        });
        PacketWorld packetWorld = world.world();
        int differing = 0;
        int[] results = new int[3];
        for (int box = 0; box < 100_000; box++) {
            double minX = random.nextDouble() * 70.0 - 30.0;
            double minY = random.nextDouble() * 120.0 - 70.0;
            double minZ = random.nextDouble() * 70.0 - 30.0;
            Box queried = new Box(
                    minX,
                    minY,
                    minZ,
                    minX + random.nextDouble() * 12.0,
                    minY + random.nextDouble() * 12.0,
                    minZ + random.nextDouble() * 12.0);
            int kindIndex = random.nextInt(BlockKind.values().length + 1);
            TriState expected;
            TriState result;
            if (kindIndex < BlockKind.values().length) {
                BlockKind kind = BlockKind.values()[kindIndex];
                expected = everyBlock(
                        packetWorld,
                        queried,
                        state -> (kinds.kinds(id(state)) & kind.bit()) != 0,
                        alone ->
                                packetWorld.query().box(alone).containsAny(kind).result());
                result = packetWorld.query().box(queried).containsAny(kind).result();
            } else {
                expected = everyUnloaded(packetWorld, queried);
                result =
                        packetWorld.query().box(queried).containsUnloadedBlock().result();
            }
            differing += result == expected ? 0 : 1;
            results[expected.ordinal()]++;
        }
        System.out.println("random boxes TRUE, FALSE, UNKNOWN: " + Arrays.toString(results));
        assertThat(differing).isZero();
        assertThat(Arrays.stream(results).min().orElseThrow()).isGreaterThan(4_000);
    }

    private interface StateTest {
        boolean matches(BlockState state);
    }

    private interface ReadAlone {
        TriState result(Box block);
    }

    private static TriState everyBlock(PacketWorld world, Box box, StateTest test, ReadAlone notKnown) {
        boolean unknown = false;
        BlockRange blocks =
                new BlockRange().set(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
        while (blocks.next()) {
            int x = blocks.x();
            int y = blocks.y();
            int z = blocks.z();
            TriState found = switch (world.block(x, y, z)) {
                case PossibleBlock.Certain(BlockState state) -> TriState.of(test.matches(state));
                case PossibleBlock.Either(BlockState first, BlockState second) ->
                    test.matches(first) == test.matches(second) ? TriState.of(test.matches(first)) : TriState.UNKNOWN;
                case PossibleBlock.Unknown _ -> notKnown.result(new Box(x, y, z, x + 0.5, y + 0.5, z + 0.5));
            };
            if (found.isTrue()) {
                return TriState.TRUE;
            }
            unknown |= found.isUnknown();
        }
        return unknown ? TriState.UNKNOWN : TriState.FALSE;
    }

    private static TriState everyUnloaded(PacketWorld world, Box box) {
        boolean unknown = false;
        for (int x = floor(box.minX()); x <= floor(box.maxX()); x++) {
            for (int z = floor(box.minZ()); z <= floor(box.maxZ()); z++) {
                TriState unloaded = world.loaded(x >> 4, z >> 4).not();
                if (unloaded.isTrue()) {
                    return TriState.TRUE;
                }
                unknown |= unloaded.isUnknown();
            }
        }
        return unknown ? TriState.UNKNOWN : TriState.FALSE;
    }

    // the lowest ten sections, a third of them air, a third of one state and a third mixed
    private void fillRandomly(List<ChunkSection> sections, Random random) {
        for (int index = 0; index < 10; index++) {
            ChunkSection section = sections.get(index);
            switch (random.nextInt(3)) {
                case 0 -> {}
                case 1 -> world.fill(section, TYPES.get(random.nextInt(TYPES.size())));
                default -> {
                    for (int place = 0; place < 4096; place++) {
                        BlockState state = world.chunks().state(TYPES.get(random.nextInt(TYPES.size())));
                        section.blockStates().set(place & 15, place >> 8, place >> 4 & 15, state);
                    }
                }
            }
        }
    }

    private int id(BlockState state) {
        return world.player().user().data().blockStates().idOf(state);
    }

    private static int floor(double value) {
        return (int) Math.floor(value);
    }
}
