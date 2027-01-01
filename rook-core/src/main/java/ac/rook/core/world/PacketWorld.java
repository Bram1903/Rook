/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world;

import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.inventory.Inventory;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.state.TriState;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.block.shape.CertainOutline;
import ac.rook.core.world.border.WorldBorder;
import ac.rook.core.world.change.PendingBlocks;
import ac.rook.core.world.change.ShapeUpdates;
import ac.rook.core.world.change.moving.MovingBlocks;
import ac.rook.core.world.change.moving.MovingPistons;
import ac.rook.core.world.change.moving.PistonListener;
import ac.rook.core.world.change.moving.ShulkerLids;
import ac.rook.core.world.change.prediction.Prediction;
import ac.rook.core.world.change.prediction.Predictions;
import ac.rook.core.world.change.prediction.server.PredictionSequence;
import ac.rook.core.world.chunk.Chunk;
import ac.rook.core.world.chunk.ClientChunks;
import ac.rook.core.world.chunk.Section;
import ac.rook.core.world.chunk.SectionStore;
import ac.rook.core.world.collision.shape.PowderSnow;
import ac.rook.core.world.query.BlockArea;
import ac.rook.core.world.query.BlockReads;
import ac.rook.core.world.query.CachedBlocks;
import ac.rook.core.world.query.WorldQuery;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

public final class PacketWorld {

    @Getter(AccessLevel.PACKAGE)
    private final BlockKinds kinds;

    @Getter(AccessLevel.PACKAGE)
    private final ClientChunks chunks;

    @Getter(AccessLevel.PACKAGE)
    private final PendingBlocks pending;

    @Getter
    private final Predictions predictions;

    @Getter
    private final PredictionSequence predictionSequence;

    @Getter(AccessLevel.PACKAGE)
    private final MovingPistons pistons;

    @Getter(AccessLevel.PACKAGE)
    private final ShulkerLids shulkerLids;

    @Getter
    private final MovingBlocks moving;

    @Getter(AccessLevel.PACKAGE)
    private final ShapeUpdates shapeUpdates;

    @Getter
    private final WorldBorder border;

    @Getter
    private final PowderSnow powderSnow;

    private final PredictedOutline predictedOutline;
    private final PredictedOutline outlineBeforeAck;
    private final CachedBlocks cached = new CachedBlocks();
    private final BlockReads reads = new BlockReads();
    private final WorldQuery query;
    private final ProtocolUser user;

    public PacketWorld(
            ProtocolUser user,
            Transactions transactions,
            ClientTicks ticks,
            Positions positions,
            Inventory inventory,
            Vehicle vehicle,
            SectionStore store) {
        this.kinds = store.kinds();
        this.chunks = new ClientChunks(transactions, positions);
        this.pending = new PendingBlocks(transactions, kinds);
        this.predictions = new Predictions(transactions, ticks, positions, this::serverBlock, kinds);
        this.predictionSequence = new PredictionSequence(transactions);
        this.pistons = new MovingPistons(transactions, ticks.rate());
        this.shulkerLids = new ShulkerLids(transactions, ticks);
        this.moving = new MovingBlocks(pistons, shulkerLids);
        this.shapeUpdates = new ShapeUpdates(transactions, chunks, kinds);
        this.border = new WorldBorder(transactions, ticks.rate());
        this.powderSnow = new PowderSnow(user, inventory.menu(), positions, vehicle);
        this.query = new WorldQuery(chunks, pending, predictions, pistons, kinds, cached, reads);
        this.predictedOutline = new PredictedOutline(this, new CurrentBlocks());
        this.outlineBeforeAck = new PredictedOutline(this, new BlocksBeforeAck());
        this.user = user;

        pending.listen(predictions::blockReplaced);
    }

    public void listen(PistonListener listener) {
        pistons.listen(listener);
    }

    public WorldQuery query() {
        return query;
    }

    public GameData data() {
        return user.data();
    }

    public BlockState blockState(int stateId) {
        return kinds.certain(stateId).state();
    }

    public boolean areAll(BlockKind kind, Set<BlockType> blocks) {
        return kinds.areAll(kind, blocks);
    }

    // Level.getBlockState
    public PossibleBlock block(int x, int y, int z) {
        PossibleBlock cachedBlock = cached.block(x, y, z, kinds);
        if (cachedBlock != null) {
            return cachedBlock;
        }
        PossibleBlock block = blockWithoutPrediction(Prediction.NO_SEQUENCE, x, y, z);
        cached.put(x, y, z, block);
        return block;
    }

    public long blocksRead() {
        return reads.count();
    }

    public PossibleBlock blockWithoutPrediction(int sequence, int x, int y, int z) {
        PossibleBlock sent = serverBlock(x, y, z);
        if (mayBePushed(sent, x, y, z)) {
            return PossibleBlock.UNKNOWN;
        }
        boolean predicted = predictions.coversWithout(sequence, x, y, z) || predictions.mayKeepReplaced(x, y, z);
        return predicted ? predictions.block(sent, sequence, x, y, z) : sent;
    }

    public PossibleBlock blockBeforeAck(int x, int y, int z) {
        return predictions.blockBeforeAck(unpredictedBlock(x, y, z), x, y, z);
    }

    // what certainly was in the way of the client there until an ack of this tick
    public Shape solidBeforeAck(int x, int y, int z) {
        boolean collides =
                serverBlock(x, y, z) instanceof PossibleBlock.Certain(BlockState sent) && sent.collisionShape() != null;
        return collides ? outlineBeforeAck.of(blockBeforeAck(x, y, z), x, y, z) : CertainOutline.NONE;
    }

    public PossibleBlock unpredictedBlock(int x, int y, int z) {
        PossibleBlock sent = serverBlock(x, y, z);
        return mayBePushed(sent, x, y, z) ? PossibleBlock.UNKNOWN : sent;
    }

    // PistonBaseBlock.moveBlocks: a block beside the ones it moves only updates its shape
    private boolean mayBePushed(PossibleBlock sent, int x, int y, int z) {
        if (!pistons.covers(x, y, z)) {
            return false;
        }
        boolean moves = pistons.pushedKinds(x, y, z) != 0;
        if (!moves && sent instanceof PossibleBlock.Unknown unknown && unknown.shapeUpdate() != null) {
            return false;
        }
        return !(sent instanceof PossibleBlock.Certain(BlockState state))
                || (moves
                        ? !kinds.immovable(state)
                        : kinds.summary(state.type()).updatesShape());
    }

    public PossibleBlock serverBlock(int x, int y, int z) {
        Chunk chunk = chunks.readable(x >> 4, z >> 4);
        if (chunk == null) {
            Chunk possible = chunks.possible(x >> 4, z >> 4);
            if (possible != null) {
                return blockOrVoidAir(possible, x, y, z);
            }
            // ClientChunkCache.getChunk, its empty chunk
            boolean noChunk = chunks.loaded(x >> 4, z >> 4).isFalse();
            return noChunk ? kinds.certain(kinds.voidAir()) : PossibleBlock.UNKNOWN;
        }
        return serverBlock(chunk, x, y, z);
    }

    private PossibleBlock blockOrVoidAir(Chunk chunk, int x, int y, int z) {
        BlockState voidAir = kinds.state(kinds.voidAir());
        if (!(serverBlock(chunk, x, y, z) instanceof PossibleBlock.Certain(BlockState sent))) {
            return PossibleBlock.UNKNOWN;
        }
        if (chunk.replaced() == null) {
            return new PossibleBlock.Either(voidAir, sent);
        }
        if (!(serverBlock(chunk.replaced(), x, y, z) instanceof PossibleBlock.Certain(BlockState replaced))) {
            return PossibleBlock.UNKNOWN;
        }
        return replaced.equals(sent)
                ? new PossibleBlock.Either(voidAir, sent)
                : new PossibleBlock.Unknown(List.of(
                        kinds.summary(voidAir.type()), kinds.summary(sent.type()), kinds.summary(replaced.type())));
    }

    private PossibleBlock serverBlock(Chunk chunk, int x, int y, int z) {
        Section section = chunk.section(y >> 4);
        if (section == null) {
            return kinds.certain(kinds.voidAir());
        }
        reads.add();
        int stored = section.stateId(x, y, z);
        if (stored == Section.UNKNOWN) {
            return pending.possibleBlock(chunk, x, y, z, chunk.unknownBlock(x, y, z));
        }
        return pending.possibleBlock(chunk, x, y, z, stored);
    }

    public Shape certainOutline(PossibleBlock block, int x, int y, int z) {
        return predictedOutline.of(block, x, y, z);
    }

    public boolean blocksPending() {
        return pending.any();
    }

    // null where the client may have given it another shape
    public @Nullable BlockState newestServerBlock(int x, int y, int z) {
        BlockState pending = pendingBlock(x, y, z);
        if (pending != null) {
            return pending;
        }
        return serverBlock(x, y, z) instanceof PossibleBlock.Certain(BlockState sent) ? sent : null;
    }

    public @Nullable BlockState pendingBlock(int x, int y, int z) {
        Chunk chunk = chunks.readable(x >> 4, z >> 4);
        return chunk == null ? null : pending.newest(chunk, x, y, z);
    }

    public boolean pendingMayBe(BlockKind kind, int x, int y, int z) {
        BlockState pending = pendingBlock(x, y, z);
        return pending != null && mayBe(kind, pending);
    }

    public boolean serverMayHave(BlockKind kind, int x, int y, int z) {
        return switch (serverBlock(x, y, z)) {
            case PossibleBlock.Certain(BlockState state) -> mayBe(kind, state);
            case PossibleBlock.Either(BlockState first, BlockState second) -> mayBe(kind, first) || mayBe(kind, second);
            case PossibleBlock.Unknown _ -> true;
        };
    }

    private boolean mayBe(BlockKind kind, BlockState state) {
        return kinds.summary(state.type()).mayBe(kind.bit());
    }

    public void leaveBed(int x, int y, int z) {
        shapeUpdates.leaveBed(x, y, z);
    }

    public TriState loaded(int chunkX, int chunkZ) {
        return chunks.loaded(chunkX, chunkZ);
    }

    // BiomeManager.getBiome, which takes the biome of a cell at most two blocks away
    public boolean mayRain(int x, int z, int minY, int maxY) {
        for (int chunkX = x - 2 >> 4; chunkX <= x + 2 >> 4; chunkX++) {
            for (int chunkZ = z - 2 >> 4; chunkZ <= z + 2 >> 4; chunkZ++) {
                Chunk chunk = chunks.readable(chunkX, chunkZ);
                if (chunk == null || chunk.mayRain(minY - 2 >> 4, maxY + 2 >> 4)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean mayNotHaveLoaded(int minX, int minZ, int maxX, int maxZ) {
        for (int chunkX = minX >> 4; chunkX <= maxX >> 4; chunkX++) {
            for (int chunkZ = minZ >> 4; chunkZ <= maxZ >> 4; chunkZ++) {
                if (chunks.mayNotHaveLoaded(chunkX, chunkZ)) {
                    return true;
                }
            }
        }
        return false;
    }

    // Level.hasChunksAt
    public TriState hasChunksAt(int minX, int minZ, int maxX, int maxZ) {
        if (BlockArea.tooManyChunks(minX >> 4, minZ >> 4, maxX >> 4, maxZ >> 4)) {
            return TriState.UNKNOWN;
        }
        TriState loaded = TriState.TRUE;
        for (int chunkX = minX >> 4; chunkX <= maxX >> 4; chunkX++) {
            for (int chunkZ = minZ >> 4; chunkZ <= maxZ >> 4; chunkZ++) {
                loaded = loaded.and(chunks.loaded(chunkX, chunkZ));
            }
        }
        return loaded;
    }

    private final class CurrentBlocks implements PredictedOutline.BlockView {

        @Override
        public PossibleBlock block(int x, int y, int z) {
            return PacketWorld.this.block(x, y, z);
        }

        @Override
        public boolean covers(int x, int y, int z) {
            return predictions.covers(x, y, z);
        }

        @Override
        public boolean forLook() {
            return true;
        }
    }

    private final class BlocksBeforeAck implements PredictedOutline.BlockView {

        @Override
        public PossibleBlock block(int x, int y, int z) {
            return blockBeforeAck(x, y, z);
        }

        @Override
        public boolean covers(int x, int y, int z) {
            return predictions.endingCovers(x, y, z);
        }

        @Override
        public boolean forLook() {
            return false;
        }
    }
}
