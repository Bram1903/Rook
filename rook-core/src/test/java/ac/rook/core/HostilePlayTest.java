/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core;

import ac.rook.core.check.ViolationLog;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;
import ac.rook.protocol.registry.packed.PackedRegistry;
import ac.rook.protocol.registry.packed.PackedRegistryEntry;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

class HostilePlayTest {

    private static final int LONGEST = 120;
    private static final int CHANGED = 40;
    private static final int PACKETS = 6_000;
    private static final int FIRST_HOTBAR_SLOT = 36;
    private static final int HOTBAR_SIZE = 9;
    private static final double[] NUMBERS = {
        Double.NaN,
        Double.POSITIVE_INFINITY,
        Double.NEGATIVE_INFINITY,
        Double.MAX_VALUE,
        -Double.MAX_VALUE,
        Double.MIN_VALUE,
        3.0E7,
        -3.0E7,
        1.0E10,
        0.5
    };

    private final Random random = new Random(20261224);
    private final List<LogRecord> failures = new ArrayList<>();

    enum Omits {
        NOTHING,
        TICK_ENDS,
        PONGS,
        TICK_ENDS_AND_PONGS
    }

    static List<Arguments> plays() {
        List<Arguments> plays = new ArrayList<>();
        for (Release release : List.of(Release.V1_21_4, Release.V26_4)) {
            for (Omits omits : Omits.values()) {
                plays.add(Arguments.of(release, omits));
            }
        }
        return plays;
    }

    @ParameterizedTest
    @MethodSource("plays")
    @Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void noPacketStopsOrBreaksRook(Release release, Omits omits) {
        Logger logger = Logger.getLogger(PlaySession.class.getName());
        logger.addHandler(new Failures());
        List<byte[]> packets = packets(release);
        assertThat(packets).hasSizeGreaterThan(300);
        play(release, packets, omits);
        assertThat(failures)
                .extracting(record -> record.getMessage() + " " + first(record.getThrown()))
                .isEmpty();
    }

    // what the packets of the play above do not reach: the blocks, entities, seats and menus around the player
    @ParameterizedTest
    @MethodSource("releases")
    @Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void nothingNearThePlayerStopsOrBreaksRook(Release release) {
        Logger.getLogger(PlaySession.class.getName()).addHandler(new Failures());
        HostileClient client = new HostileClient(random, release);
        WorldSession world = join(release);
        HostileServer server = new HostileServer(random, world);
        for (int step = 0; step < PACKETS; step++) {
            if (world.session().closed() != null) {
                world = join(release);
                server = new HostileServer(random, world);
            }
            if (step % 8 == 0) {
                tickNear(world, server);
            } else {
                sendNear(world.session(), client.packet(world.session(), server.ownId()));
            }
        }
        assertThat(failures)
                .extracting(record -> record.getMessage() + " " + first(record.getThrown()))
                .isEmpty();
    }

    private void tickNear(WorldSession world, HostileServer server) {
        int before = server.teleports();
        int[] pings = world.serverTick(() -> {
            for (int change = random.nextInt(4); change > 0; change--) {
                server.change();
            }
        });
        world.session().pong(pings[0]);
        for (int id = before + 1; id <= server.teleports() && world.session().closed() == null; id++) {
            int teleport = id;
            world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
                accept.id(teleport);
                accept.position(Vector3d.of(0.5, 64.0, 0.5));
                accept.rotation(new Rotation(0.0F, 0.0F));
            });
        }
        if (world.session().closed() == null) {
            world.session().pong(pings[1]);
        }
        if (world.session().closed() == null) {
            world.session().tickEnd();
        }
    }

    private static void sendNear(PlaySession session, byte @Nullable [] packet) {
        if (packet != null) {
            session.send(packet);
        }
    }

    static List<Release> releases() {
        return List.of(Release.V1_21_4, Release.V1_21_11, Release.V26_2, Release.V26_4);
    }

    // the slot sent ahead of a use holds for the rest of the tick, and the server ignores one outside the hotbar
    @Test
    void aSlotOutsideTheHotbarBehindAUseFlagsAndBreaksNothing() {
        Logger.getLogger(PlaySession.class.getName()).addHandler(new Failures());
        for (int slot : new int[] {-1, 9, 14, 40, Short.MAX_VALUE}) {
            ViolationLog flags = new ViolationLog();
            CheckRegistry registry = CheckRegistry.standard();
            WorldSession world = join(
                    new PlaySession(Release.V26_4, registry, new ConfigHolder(RookConfig.defaults(registry)), flags));
            world.session().send(Play.Serverbound.USE_ITEM, use -> {
                use.hand(InteractionHand.MAIN_HAND);
                use.rotation(new Rotation(0.0F, 0.0F));
            });
            world.session().send(Play.Serverbound.SET_CARRIED_ITEM, selected -> selected.slot(slot));
            world.session().tickEnd();
            assertThat(world.player().inventory().selectedSlot().slots())
                    .as("%s", slot)
                    .isEqualTo(1);
            assertThat(flags.lines()).anyMatch(line -> line.startsWith("flag ") && line.endsWith(" slot " + slot));
        }
        assertThat(failures).extracting(LogRecord::getMessage).isEmpty();
    }

    @Test
    @Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void aBlockThatChangesBehindAHeldPongStaysCheap() {
        WorldSession world = join(Release.V26_4);
        BlockType[] blocks = {BlockType.STONE, BlockType.AIR};
        int[] pings = world.serverTick(() -> {
            for (int change = 0; change < 200_000; change++) {
                world.block(3, 70, 3, blocks[change % 2]);
            }
        });
        world.receive(pings);
        assertThat(world.world().blocksPending()).isFalse();
    }

    @Test
    @Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void pistonsThatMoveBehindAHeldPongStayCheap() {
        WorldSession world = join(Release.V26_4);
        world.confirmed(() -> {
            for (int piston = 0; piston < 100; piston++) {
                world.block(piston & 15, 130, piston >> 4, BlockType.PISTON);
            }
        });
        for (int tick = 0; tick < 590; tick++) {
            world.serverTick(() -> {
                for (int piston = 0; piston < 100; piston++) {
                    BlockPosition at = new BlockPosition(piston & 15, 130, piston >> 4);
                    world.session().sendToClient(Play.Clientbound.BLOCK_EVENT, event -> {
                        event.position(at);
                        event.eventType(0);
                        event.eventData(1);
                        event.blockType(BlockType.PISTON);
                    });
                }
            });
        }
        assertThat(world.session().closed()).isNull();
    }

    private void play(Release release, List<byte[]> packets, Omits omits) {
        boolean ticks = omits != Omits.TICK_ENDS && omits != Omits.TICK_ENDS_AND_PONGS;
        boolean pongs = omits != Omits.PONGS && omits != Omits.TICK_ENDS_AND_PONGS;
        WorldSession world = join(release);
        for (int sent = 0; sent < PACKETS; sent++) {
            if (world.session().closed() != null) {
                world = join(release);
            }
            world.session().send(packets.get(random.nextInt(packets.size())).clone());
            if (sent % 50 == 0 && world.session().closed() == null) {
                fillHotbar(world);
            }
            if (sent % 10 == 0 && world.session().closed() == null) {
                tick(world, ticks, pongs);
            }
        }
    }

    private static void tick(WorldSession world, boolean ticks, boolean pongs) {
        int[] pings = world.serverTick(() -> {});
        if (pongs && world.session().closed() == null) {
            world.receive(pings);
        }
        if (ticks && world.session().closed() == null) {
            world.session().tickEnd();
        }
    }

    // any item may be there, as each has its own components
    private void fillHotbar(WorldSession world) {
        GameData data = world.player().user().data();
        List<ItemType> items = data.registry(Registries.ITEM).entries();
        world.confirmed(() -> {
            for (int slot = 0; slot < HOTBAR_SIZE; slot++) {
                ItemStack item = data.itemStack(items.get(random.nextInt(items.size())), 1);
                world.setSlot(0, FIRST_HOTBAR_SLOT + slot, Objects.requireNonNull(item));
            }
            if (random.nextBoolean()) {
                world.openChest(1);
            }
        });
    }

    private static WorldSession join(Release release) {
        return join(new PlaySession(release));
    }

    private static WorldSession join(PlaySession session) {
        sendOtherIds(session);
        WorldSession world = new WorldSession(session);
        world.confirmed(() -> world.groundChunk(0, 0));
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(0.5, 64.0, 0.5));
            move.rotation(new Rotation(0.0F, 0.0F));
            move.onGround(true);
        });
        world.session().tickEnd();
        return world;
    }

    // a server numbers what it sends as it likes, and ViaVersion does so for a newer client
    private static void sendOtherIds(PlaySession session) {
        GameData data = session.player().user().data();
        session.leavePlay();
        for (RegistryKey<?> key : List.of(Registries.BLOCK_TRANSFORMER, Registries.ENCHANTMENT)) {
            List<PackedRegistryEntry> entries = new ArrayList<>();
            for (RegistryEntry entry : data.registry(key).entries().reversed()) {
                entries.add(new PackedRegistryEntry(entry.identifier(), null));
            }
            session.sendToClient(
                    Configuration.Clientbound.REGISTRY_DATA,
                    sent -> sent.registry(new PackedRegistry(key.identifier(), entries)));
        }
        session.sendToClient(Configuration.Clientbound.FINISH_CONFIGURATION, _ -> {});
        session.send(Configuration.Serverbound.FINISH_CONFIGURATION, _ -> {});
        session.join();
    }

    private List<byte[]> packets(Release release) {
        PlaySession session = new PlaySession(release);
        GameData data = HeadlessProtocol.data(release);
        List<byte[]> packets = new ArrayList<>();
        for (PacketType<?> type : Play.Serverbound.types()) {
            int id = data.packetId(type);
            if (id < 0 || type.equals(Play.Serverbound.CONFIGURATION_ACKNOWLEDGED)) {
                continue;
            }
            for (byte[] whole : readable(session, data, type, id)) {
                packets.add(whole);
                addChanged(session, data, type, whole, packets);
            }
        }
        return packets;
    }

    private void addChanged(
            PlaySession session, GameData data, PacketType<?> type, byte[] whole, List<byte[]> packets) {
        for (int change = 0; change < CHANGED; change++) {
            byte[] changed = change % 2 == 0 ? withOtherNumbers(whole) : HostileClient.withOtherBytes(random, whole);
            if (session.reads(data, type, changed)) {
                packets.add(changed);
            }
        }
    }

    private static List<byte[]> readable(PlaySession session, GameData data, PacketType<?> type, int id) {
        List<byte[]> readable = new ArrayList<>();
        for (byte fill : new byte[] {0, 1}) {
            for (int length = 0; length < LONGEST && readable.size() < 4; length++) {
                byte[] packet = new byte[length + 1];
                Arrays.fill(packet, fill);
                packet[0] = (byte) id;
                if (session.reads(data, type, packet)) {
                    readable.add(packet);
                }
            }
        }
        return readable;
    }

    private byte[] withOtherNumbers(byte[] packet) {
        byte[] changed = packet.clone();
        for (int change = 0; change < 3; change++) {
            double number = NUMBERS[random.nextInt(NUMBERS.length)];
            byte[] bytes = random.nextBoolean()
                    ? ByteBuffer.allocate(Double.BYTES).putDouble(number).array()
                    : ByteBuffer.allocate(Float.BYTES).putFloat((float) number).array();
            if (changed.length > bytes.length) {
                int at = 1 + random.nextInt(changed.length - bytes.length);
                System.arraycopy(bytes, 0, changed, at, bytes.length);
            }
        }
        return changed;
    }

    private static String first(Throwable thrown) {
        if (thrown == null) {
            return "";
        }
        StackTraceElement[] trace = thrown.getStackTrace(); // empty once the JVM has compiled a throw it sees often
        return trace.length == 0 ? thrown.toString() : thrown + " at " + trace[0];
    }

    private final class Failures extends Handler {

        @Override
        public void publish(LogRecord record) {
            if (record.getThrown() != null) {
                failures.add(record);
            }
        }

        @Override
        public void flush() {}

        @Override
        public void close() {}
    }
}
