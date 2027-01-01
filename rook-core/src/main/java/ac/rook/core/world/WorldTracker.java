/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.eye.EyePositions;
import ac.rook.core.player.action.block.hit.BlockHit;
import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.core.player.replica.level.LevelListener;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.change.moving.BlockEvents;
import ac.rook.core.world.change.prediction.ghost.GhostOutcome;
import ac.rook.core.world.change.prediction.use.UsePredictions;
import ac.rook.core.world.chunk.Chunk;
import ac.rook.core.world.chunk.ClientChunks;
import ac.rook.core.world.chunk.Precipitation;
import ac.rook.core.world.chunk.Section;
import ac.rook.core.world.chunk.SectionStore;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.packet.play.clientbound.player.login.Login;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockChangedAck;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockEvent;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockUpdate;
import ac.rook.protocol.packet.play.clientbound.world.block.SectionBlocksUpdate;
import ac.rook.protocol.packet.play.clientbound.world.chunk.ChunksBiomes;
import ac.rook.protocol.packet.play.clientbound.world.chunk.ForgetLevelChunk;
import ac.rook.protocol.packet.play.clientbound.world.chunk.LevelChunkWithLight;
import ac.rook.protocol.packet.play.clientbound.world.chunk.SetChunkCacheCenter;
import ac.rook.protocol.packet.play.clientbound.world.chunk.SetChunkCacheRadius;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.world.dimension.DimensionTypeDefinition;
import ac.rook.protocol.world.level.biome.ChunkBiomes;
import lombok.Getter;

public final class WorldTracker implements LevelListener {

    private static final double BELOW_FEET = 0.2F; // Entity.getOnPosLegacy

    private final RookPlayer player;
    private final PacketWorld world;
    private final SectionStore store;
    private final Precipitation precipitation;
    private final BlockEvents blockEvents;
    private final EyePositions eyes;
    private final MutableBox underFeet = MutableBox.empty();
    private final BlockRange blocks = new BlockRange();

    @Getter
    private final UsePredictions uses;

    @Getter
    private final BlockAcks acks;

    private int serverChunkRadius = ClientChunks.DEFAULT_RADIUS;

    public WorldTracker(
            RookPlayer player, PacketWorld world, SectionStore store, RookProtocol rookProtocol, EyePositions eyes) {
        this.player = player;
        this.world = world;
        this.store = store;
        this.precipitation = new Precipitation(player.user());
        this.blockEvents = new BlockEvents(world, world.pistons(), world.shulkerLids(), world.shapeUpdates());
        this.eyes = eyes;
        this.uses = new UsePredictions(player, world, world.kinds(), eyes, rookProtocol);
        this.acks = new BlockAcks(player, world.predictions(), rookProtocol);
    }

    public void login(Login packet, AfterContext context) {
        if (!context.cancelled()) {
            serverChunkRadius = packet.chunkRadius();
        }
    }

    @Override
    public void newLevel() {
        world.chunks().newLevel(serverChunkRadius);
        world.pending().newLevel();
        world.predictions().newLevel();
        acks.newLevel();
        world.predictionSequence().newLevel();
        world.pistons().newLevel();
        world.shulkerLids().newLevel();
    }

    // ClientChunkCache.replaceWithPacketData
    public void levelChunkWithLight(LevelChunkWithLight packet, AfterContext context) {
        DimensionTypeDefinition dimension = player.level().dimensionType();
        if (context.cancelled() || dimension == null || !world.chunks().inRange(packet.x(), packet.z())) {
            return;
        }
        Section[] sections = new Section[dimension.height() >> 4];
        boolean[] rain = new boolean[sections.length];
        packet.sections(dimension, (index, section) -> {
            sections[index] = store.section(section.blockStates());
            rain[index] = precipitation.mayRainIn(section.biomes());
        });
        blockEvents.chunkUpdated(packet.x(), packet.z());
        world.chunks().replace(new Chunk(packet.x(), packet.z(), dimension.minY() >> 4, sections, rain));
    }

    // ClientChunkCache.replaceBiomes
    public void chunksBiomes(ChunksBiomes packet, AfterContext context) {
        DimensionTypeDefinition dimension = player.level().dimensionType();
        if (context.cancelled() || dimension == null) {
            return;
        }
        for (ChunkBiomes biomes : packet.chunks()) {
            Chunk chunk = world.chunks()
                    .chunk(biomes.position().x(), biomes.position().z());
            if (chunk != null) {
                boolean[] rain = new boolean[dimension.height() >> 4];
                biomes.sections(rain.length, (section, index) -> rain[index] = precipitation.mayRainIn(section));
                player.queueToPrePing(() -> chunk.addRain(rain));
                player.queueToPostPing(() -> chunk.replaceRain(rain));
            }
        }
    }

    public void forgetLevelChunk(ForgetLevelChunk packet, AfterContext context) {
        if (!context.cancelled()) {
            blockEvents.chunkUpdated(packet.x(), packet.z());
            world.chunks().drop(packet.x(), packet.z());
        }
    }

    public void setChunkCacheCenter(SetChunkCacheCenter packet, AfterContext context) {
        if (!context.cancelled()) {
            world.chunks().updateViewCenter(packet.x(), packet.z());
        }
    }

    public void setChunkCacheRadius(SetChunkCacheRadius packet, AfterContext context) {
        if (!context.cancelled()) {
            serverChunkRadius = packet.radius();
            world.chunks().updateViewRadius(packet.radius());
        }
    }

    // ClientLevel.setServerVerifiedBlockState
    public void blockUpdate(BlockUpdate packet, AfterContext context) {
        Chunk chunk = context.cancelled() ? null : world.chunks().updated(packet.x() >> 4, packet.z() >> 4);
        if (chunk != null) {
            updateBlock(chunk, packet.x(), packet.y(), packet.z(), packet.blockStateId());
        }
    }

    public void sectionBlocksUpdate(SectionBlocksUpdate packet, AfterContext context) {
        Chunk chunk = context.cancelled() ? null : world.chunks().updated(packet.sectionX(), packet.sectionZ());
        if (chunk != null) {
            packet.forEachChange((x, y, z, stateId) -> updateBlock(chunk, x, y, z, stateId));
        }
    }

    private void updateBlock(Chunk chunk, int x, int y, int z, int stateId) {
        blockEvents.blockUpdated(x, y, z, stateId);
        world.pending().add(chunk, x, y, z, stateId);
    }

    public void blockChangedAck(BlockChangedAck packet, AfterContext context) {
        if (!context.cancelled()) {
            world.predictions().blockChangedAck(packet.sequence());
        }
    }

    public void blockEvent(BlockEvent packet, AfterContext context) {
        if (!context.cancelled()) {
            blockEvents.blockEvent(packet);
        }
    }

    public void useItem(UseItem packet) {
        world.predictionSequence().predicted(packet.sequence());
        uses.useItem(packet);
        clicked(packet.sequence());
    }

    public void useItemOn(UseItemOn packet, BlockHit hit) {
        world.predictionSequence().predicted(packet.sequence());
        uses.useItemOn(packet, hit);
        clicked(packet.sequence());
    }

    public void resolveLooks() {
        uses.resolveLooks(player.blockHits());
    }

    // MultiPlayerGameMode.startDestroyBlock, continueDestroyBlock
    public void playerAction(PlayerAction packet) {
        PlayerAction.Action action = packet.action();
        if (PlayerActions.breaks(action)) {
            world.predictionSequence().predicted(packet.sequence());
            boolean unstarted = PlayerAction.Action.STOP_DESTROY_BLOCK.equals(action)
                    && player.dig().finishedUnstarted(player.ticks().count() + 1);
            if (!unstarted) {
                world.predictions().destroyBlock(packet.x(), packet.y(), packet.z(), packet.sequence());
                clicked(packet.sequence());
            }
        }
    }

    private void clicked(int sequence) {
        PossiblePosition putBack = eyes.putBack();
        if (putBack != null) {
            world.predictions().clickedFrom(sequence, putBack);
        }
    }

    public void mitigated(int sequence) {
        world.predictions().end(sequence, GhostOutcome.MITIGATED);
    }

    public void denied(int sequence) {
        world.predictions().end(sequence, GhostOutcome.DENIED);
    }

    // Entity.applyEffectsFromBlocks, on what held the player up before it moved off it as well
    public void entitiesTicked() {
        SentPosition at = player.positions().current();
        if (!at.onGround()) {
            return;
        }
        Positions positions = player.positions();
        double halfWidth = player.eye().largestSize().width() / 2.0;
        double y = at.y() - BELOW_FEET;
        underFeet
                .between(at.x(), y, at.z(), positions.startX(), y, positions.startZ())
                .inflate(halfWidth, 0.0, halfWidth);
        if (BlockArea.tooLarge(underFeet)) {
            return;
        }
        blocks.set(underFeet);
        while (blocks.next()) {
            if (world.serverBlock(blocks.x(), blocks.y(), blocks.z())
                    .matches(BlockKinds::lightsWhenTouched)
                    .isTrue()) {
                stepOnOre(blocks.x(), blocks.y(), blocks.z());
            }
        }
    }

    // RedStoneOreBlock.stepOn lights it ahead of the server
    private void stepOnOre(int x, int y, int z) {
        Box ore = new Box(x, y, z, x + 1.0, y + 1.0, z + 1.0);
        Box line = world.predictions().shapeLine(ore);
        if (!line.equals(ore)) {
            world.shapeUpdates().updateLine(line);
        }
    }

    public void tickEnd() {
        world.chunks().tickEnd();
    }

    public void serverTickEnd() {
        world.pistons().serverTickEnd();
        acks.serverTickEnd();
    }
}
