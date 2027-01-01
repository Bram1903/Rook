/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world;

import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.simulation.environment.collision.EntityColliders;
import ac.rook.core.simulation.environment.ground.StandingGround;
import ac.rook.core.simulation.environment.player.pose.PlayerSize;
import ac.rook.core.world.collision.ServerSurroundings;
import ac.rook.core.world.collision.ground.StandingQuery;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.position.ChunkPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.inventory.MenuType;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.level.chunk.ChunkSection;

import java.util.List;
import java.util.function.Consumer;

public final class WorldSession {

    private static final long TICK_NANOS = 50_000_000L;

    private final PlaySession session;
    private final TestChunks chunks;
    private long nanos;

    public WorldSession(Release release) {
        this(new PlaySession(release));
    }

    public WorldSession(Release release, CheckRegistry registry) {
        this(new PlaySession(
                release, registry, new ConfigHolder(RookConfig.defaults(registry)), ViolationListener.none()));
    }

    public WorldSession(PlaySession session) {
        this.session = session;
        this.chunks = new TestChunks(session.player().user().data());
    }

    public PlaySession session() {
        return session;
    }

    public RookPlayer player() {
        return session.player();
    }

    public PacketWorld world() {
        return session.player().world();
    }

    public TestChunks chunks() {
        return chunks;
    }

    public void advanceTick() {
        session.advanceTo(nanos += TICK_NANOS);
    }

    public int[] serverTick(Runnable sent) {
        advanceTick();
        session.serverTickStart();
        sent.run();
        session.serverTickEnd();
        List<Integer> pings = session.pings();
        return new int[] {pings.get(pings.size() - 2), pings.get(pings.size() - 1)};
    }

    public void receive(int[] pings) {
        session.pong(pings[0]);
        session.pong(pings[1]);
    }

    public void confirmed(Runnable sent) {
        receive(serverTick(sent));
    }

    public void standAt(double x, double y, double z) {
        session.send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        session.send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(x, y, z));
            move.onGround(true);
        });
        session.tickEnd();
    }

    public StandingGround standingGround() {
        PacketWorld world = world();
        return new StandingGround(
                new StandingQuery(world),
                new EntityColliders(player().entities(), player().entities()::mayCollide),
                new ServerSurroundings(world, player().user().protocol()),
                world.border(),
                new PlayerSize(world.data()));
    }

    public void chunk(int x, int z, Consumer<List<ChunkSection>> fill) {
        session.sendToClient(Play.Clientbound.LEVEL_CHUNK_WITH_LIGHT, chunk -> chunks.fill(chunk, x, z, fill));
    }

    public void groundChunk(int x, int z) {
        chunk(x, z, sections -> {
            for (int section = 0; section < 8; section++) {
                fill(sections.get(section), BlockType.STONE);
            }
        });
    }

    public void forget(int x, int z) {
        session.sendToClient(Play.Clientbound.FORGET_LEVEL_CHUNK, forget -> forget.position(new ChunkPosition(x, z)));
    }

    public void center(int x, int z) {
        session.sendToClient(
                Play.Clientbound.SET_CHUNK_CACHE_CENTER, center -> center.position(new ChunkPosition(x, z)));
    }

    public void radius(int radius) {
        session.sendToClient(Play.Clientbound.SET_CHUNK_CACHE_RADIUS, packet -> packet.radius(radius));
    }

    public void block(int x, int y, int z, BlockType type) {
        session.sendToClient(Play.Clientbound.BLOCK_UPDATE, update -> {
            update.position(new BlockPosition(x, y, z));
            update.blockState(chunks.state(type));
        });
    }

    public void fill(ChunkSection section, BlockType type) {
        for (int index = 0; index < 4096; index++) {
            section.blockStates().set(index & 15, index >> 8, index >> 4 & 15, chunks.state(type));
        }
    }

    public void openChest(int containerId) {
        session.sendToClient(Play.Clientbound.OPEN_SCREEN, packet -> {
            packet.containerId(containerId);
            packet.menuType(MenuType.GENERIC_9X3);
            packet.title(Text.literal("Chest"));
        });
    }

    public void setSlot(int containerId, int slot, ItemStack item) {
        session.sendToClient(Play.Clientbound.CONTAINER_SET_SLOT, packet -> {
            packet.containerId(containerId);
            packet.slot(slot);
            packet.item(item);
        });
    }
}
