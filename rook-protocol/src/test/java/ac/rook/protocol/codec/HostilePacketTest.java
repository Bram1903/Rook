/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec;

import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.handshake.Handshake;
import ac.rook.protocol.packet.login.Login;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCreativeModeSlot;
import ac.rook.protocol.packet.status.Status;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import com.sun.management.ThreadMXBean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.management.ManagementFactory;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

// bytes a client could send in place of a packet, for every type of every release: they are rejected or read inside the
// packet, whatever a length or a count in them says, and cost no more memory than their own size explains
class HostilePacketTest {

    private static final int LONGEST = 400;
    private static final int CHANGED = 60;
    // a list of the smallest elements makes an object or two for each byte
    private static final int MEMORY_PER_BYTE = 200;
    private static final int MEMORY = 128 * 1024;
    private static final int DEEP = 200_000;
    private static final int LEVELS = 250;
    private static final int NAME_PAIRS = 15;
    private static final int BUNDLE_LEVELS = 3;
    private static final int BUNDLE_STACKS = 8;
    private static final int ROUNDS = 20_000;
    private static final int TEXT_LINES = 6;
    private static final int TEXT_CHARACTERS = 40;
    private static final byte LIST_TAG = 9;
    private static final byte[][] LENGTHS = {
        {-1, -1, -1, -1, 7}, {-1, -1, -1, -1, 15}, {-1, -1, 3}, {-128, -128, -128, -128, 8}, {127}, {-1}, {0}
    };
    private static final Set<String> NOT_FIELDS =
            Set.of("values", "raw", "hashCode", "toString", "getClass", "notify", "notifyAll", "wait");
    private static final ThreadMXBean THREADS = (ThreadMXBean) ManagementFactory.getThreadMXBean();

    private final RookProtocol rook =
            HeadlessProtocol.start(Logger.getLogger("HostilePacketTest")).protocol();
    private final Random random = new Random(20261223);

    static Stream<Release> newestOfEachProtocol() {
        return Release.all().stream()
                .filter(release -> release.equals(release.protocol().newest()));
    }

    @ParameterizedTest
    @MethodSource("newestOfEachProtocol")
    @Timeout(120)
    void areRejectedOrReadInsideThePacket(Release release) {
        GameData data = HeadlessProtocol.data(release);
        List<String> readable = new ArrayList<>();
        for (PacketType<?> type : types()) {
            int id = data.packetId(type);
            if (id < 0) {
                continue;
            }
            List<byte[]> whole = readable(data, type, id);
            if (!whole.isEmpty()) {
                readable.add(type.toString());
            }
            for (byte[] packet : whole) {
                for (int length = 1; length < packet.length; length++) {
                    read(data, type, Arrays.copyOf(packet, length));
                }
                for (int change = 0; change < CHANGED; change++) {
                    read(data, type, changed(packet));
                }
            }
            for (int change = 0; change < CHANGED; change++) {
                byte[] noise = new byte[random.nextInt(LONGEST)];
                random.nextBytes(noise);
                read(data, type, packet(id, noise));
            }
        }
        // without packets that can be read there is nothing to cut, and the test would show nothing
        assertThat(readable).hasSizeGreaterThan(120);
    }

    // each list holds one list, deeper than a thread's stack goes
    @ParameterizedTest
    @MethodSource("newestOfEachProtocol")
    @Timeout(10)
    void areNotFollowedToAnyDepth(Release release) {
        GameData data = HeadlessProtocol.data(release);
        PacketType<?> type = Play.Clientbound.SYSTEM_CHAT;
        byte[] lists = new byte[5 * DEEP];
        for (int at = 0; at < lists.length; at += 5) {
            lists[at] = LIST_TAG;
            lists[at + 4] = at + 5 < lists.length ? (byte) 1 : 0;
        }
        byte[] fields = new byte[lists.length + 2];
        fields[0] = LIST_TAG;
        System.arraycopy(lists, 0, fields, 1, lists.length);

        assertThat(read(data, type, packet(data.packetId(type), fields))).isFalse();
    }

    // two stacks of the same value whose patches differ behind the nested one on every level
    @Test
    @Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void compareNestedStacksInTime() {
        GameData data = HeadlessProtocol.data(Release.V1_21_4);
        ItemStack stack = creativeStack(data, nested(data, "max_stack_size", 64));
        ItemStack other = creativeStack(data, nested(data, "repair_cost", 0));

        assertThat(stack.equals(other)).isEqualTo(other.equals(stack));
        assertThat(stack.hashCode()).isEqualTo(stack.hashCode());
    }

    // "an" and "c0" hash alike, and so does every name made of them
    @Test
    @Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void readNamesThatHashAlikeInTime() {
        GameData data = HeadlessProtocol.data(Release.V1_21_4);
        Written fields = new Written().numbers(1, item(data), 1, 0, component(data, "trim"), 0);
        fields.string("a").numbers(1, 1 << NAME_PAIRS);
        for (int name = 0; name < 1 << NAME_PAIRS; name++) {
            StringBuilder pairs = new StringBuilder();
            for (int pair = 0; pair < NAME_PAIRS; pair++) {
                pairs.append((name >> pair & 1) == 0 ? "an" : "c0");
            }
            fields.string(pairs.toString()).string("b");
        }
        fields.bytes(8, 0, 1, 't').numbers(0).string("a").numbers(1).bytes(8, 0, 1, 't', 0, 1);
        ItemStack stack = creativeStack(data, fields);

        assertThat(stack.hashCode()).isEqualTo(stack.hashCode());
    }

    // a stack with long lines of text, each byte of it changed in turn: the walk that jumps what was checked once
    // never jumps bytes that were not, so the changed packet is rejected or read as any other
    @ParameterizedTest
    @MethodSource("newestOfEachProtocol")
    @Timeout(120)
    void areRejectedOrReadInsideALongText(Release release) {
        GameData data = HeadlessProtocol.data(release);
        PacketType<SetCreativeModeSlot> type = Play.Serverbound.SET_CREATIVE_MODE_SLOT;
        byte[] packet = longText(data, type);
        assertThat(read(data, type, packet)).isTrue();
        int rejected = 0;
        for (int at = 3; at < packet.length; at++) {
            for (int value : new int[] {0xFF, 0x80, 0xE2, packet[at] + 1, random.nextInt(256)}) {
                byte[] changed = packet.clone();
                changed[at] = (byte) value;
                rejected += read(data, type, changed) ? 0 : 1;
            }
            // 0xFF starts no character and is no length that fits
            byte[] broken = packet.clone();
            broken[at] = (byte) 0xFF;
            if (packet[at] == 'x' || packet[at] == (byte) 0x82) {
                assertThat(read(data, type, broken)).as("0xFF at %s", at).isFalse();
            }
        }
        assertThat(rejected).isGreaterThan(packet.length);
    }

    // lines of plain and of three byte characters, with and without the length of the component before it
    private byte[] longText(GameData data, PacketType<SetCreativeModeSlot> type) {
        Written lines = new Written().numbers(TEXT_LINES);
        for (int line = 0; line < TEXT_LINES; line++) {
            lines.bytes(8, 0, 3 * TEXT_CHARACTERS);
            for (int character = 0; character < TEXT_CHARACTERS; character++) {
                if (line % 2 == 0) {
                    lines.bytes('x', 'x', 'x');
                } else {
                    lines.bytes(0xE2, 0x82, 0xAC);
                }
            }
        }
        for (boolean delimited : new boolean[] {false, true}) {
            Written fields = new Written().numbers(0, 36, 1, item(data), 1, 0, component(data, "lore"));
            if (delimited) {
                fields.numbers(lines.at);
            }
            byte[] start = fields.buffer.copy(0, fields.at);
            byte[] all = Arrays.copyOf(start, start.length + lines.at);
            System.arraycopy(lines.buffer.copy(0, lines.at), 0, all, start.length, lines.at);
            byte[] packet = packet(data.packetId(type), all);
            if (readAll(data, type, packet)) {
                return packet;
            }
        }
        throw new AssertionError("No stack with lore is read on " + data);
    }

    // a stack is read lazily, by the thread of its connection and by any thread that got it handed: both walk the
    // stacks and the pages inside it at once and must come to the stack one thread reads alone
    @Test
    @Timeout(value = 120, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void twoThreadsReadTheSameNestedStack() throws Exception {
        GameData data = HeadlessProtocol.data(Release.V1_21_4);
        Written fields = new Written();
        bundles(data, fields, BUNDLE_LEVELS);
        int alone = creativeStack(data, fields).hashCode();
        ExecutorService threads = Executors.newFixedThreadPool(2);
        try {
            for (int round = 0; round < ROUNDS; round++) {
                ItemStack stack = creativeStack(data, fields);
                CyclicBarrier together = new CyclicBarrier(2);
                Callable<Integer> read = () -> {
                    together.await();
                    return stack.hashCode();
                };
                Future<Integer> first = threads.submit(read);
                Future<Integer> second = threads.submit(read);
                assertThat(first.get()).as("round %s", round).isEqualTo(alone);
                assertThat(second.get()).as("round %s", round).isEqualTo(alone);
            }
        } finally {
            threads.shutdownNow();
        }
    }

    private static void bundles(GameData data, Written fields, int levels) {
        if (levels == 0) {
            int page = 'a' + fields.at % 5;
            fields.numbers(1, item(data), 1, 0, component(data, "writable_book_content"), 2);
            fields.numbers(1, page, 0, 2, page, page, 0);
            return;
        }
        fields.numbers(1, item(data), 1, 0, component(data, "bundle_contents"), BUNDLE_STACKS);
        for (int stack = 0; stack < BUNDLE_STACKS; stack++) {
            bundles(data, fields, levels - 1);
        }
    }

    private static Written nested(GameData data, String component, int value) {
        Written fields = new Written();
        for (int level = 0; level < LEVELS; level++) {
            fields.numbers(1, item(data), 2, 0, component(data, "bundle_contents"), 1);
        }
        fields.numbers(1, item(data), 0, 0);
        for (int level = 0; level < LEVELS; level++) {
            fields.numbers(component(data, component), value);
        }
        return fields;
    }

    private ItemStack creativeStack(GameData data, Written item) {
        PacketType<SetCreativeModeSlot> type = Play.Serverbound.SET_CREATIVE_MODE_SLOT;
        byte[] slot = {0, 36};
        byte[] fields = Arrays.copyOf(slot, slot.length + item.at);
        System.arraycopy(item.buffer.copy(0, item.at), 0, fields, slot.length, item.at);
        return rook.codec()
                .decode(data, type, packet(data.packetId(type), fields))
                .item();
    }

    private static int item(GameData data) {
        return data.registry(Registries.ITEM).idOf(ItemType.STONE);
    }

    private static int component(GameData data, String name) {
        return data.tables().components().ids().idOf(name);
    }

    private static final class Written {
        private static final VarIntCodec NUMBER = new VarIntCodec();
        private static final StringCodec STRING = new StringCodec();

        private final Buffer buffer = new Buffer();
        private int at;

        private Written numbers(int... numbers) {
            for (int number : numbers) {
                at = NUMBER.encode(buffer, at, number);
            }
            return this;
        }

        private Written string(String string) {
            at = STRING.encode(buffer, at, string);
            return this;
        }

        private Written bytes(int... bytes) {
            for (int next : bytes) {
                buffer.putByte(at++, next);
            }
            return this;
        }
    }

    // packets of one repeated byte, as a count of none and a number of nothing are most often allowed
    private List<byte[]> readable(GameData data, PacketType<?> type, int id) {
        List<byte[]> readable = new ArrayList<>();
        for (byte fill : new byte[] {0, 1, 2}) {
            for (int length = 0; length < LONGEST && readable.size() < 6; length++) {
                byte[] fields = new byte[length];
                Arrays.fill(fields, fill);
                byte[] packet = packet(id, fields);
                if (read(data, type, packet)) {
                    readable.add(packet);
                }
            }
        }
        return readable;
    }

    private byte[] changed(byte[] packet) {
        byte[] lying = LENGTHS[random.nextInt(LENGTHS.length)];
        int at = 1 + random.nextInt(packet.length);
        byte[] changed = Arrays.copyOf(packet, packet.length + lying.length);
        System.arraycopy(lying, 0, changed, at, lying.length);
        System.arraycopy(packet, at, changed, at + lying.length, packet.length - at);
        return random.nextBoolean() ? changed : Arrays.copyOf(changed, packet.length);
    }

    private static byte[] packet(int id, byte[] fields) {
        byte[] start = id < 128 ? new byte[] {(byte) id} : new byte[] {(byte) (id | 128), (byte) (id >> 7)};
        byte[] packet = Arrays.copyOf(start, start.length + fields.length);
        System.arraycopy(fields, 0, packet, start.length, fields.length);
        return packet;
    }

    private boolean read(GameData data, PacketType<?> type, byte[] bytes) {
        long before = THREADS.getCurrentThreadAllocatedBytes();
        boolean read = readAll(data, type, bytes);
        if (THREADS.getCurrentThreadAllocatedBytes() - before > mostMemory(bytes)) {
            // a class loaded by the first read costs memory once, and a length that lies costs it again
            before = THREADS.getCurrentThreadAllocatedBytes();
            readAll(data, type, bytes);
            assertThat(THREADS.getCurrentThreadAllocatedBytes() - before)
                    .as("memory for %s of %s", type, Arrays.toString(bytes))
                    .isLessThan(mostMemory(bytes));
        }
        return read;
    }

    private static long mostMemory(byte[] bytes) {
        return MEMORY + (long) MEMORY_PER_BYTE * bytes.length;
    }

    private boolean readAll(GameData data, PacketType<?> type, byte[] bytes) {
        Packet packet;
        try {
            packet = rook.codec().decode(data, type, bytes);
        } catch (IllegalArgumentException rejected) {
            assertThat(rejected).hasMessageStartingWith("Failed to decode");
            return false;
        }
        for (Method field : packet.getClass().getMethods()) {
            if (field.getParameterCount() == 0
                    && field.getReturnType() != void.class
                    && !Modifier.isStatic(field.getModifiers())
                    && !NOT_FIELDS.contains(field.getName())) {
                readField(packet, field, bytes);
            }
        }
        return true;
    }

    // a number no value has in this release is told as such, and anything else thrown is a read that went wrong
    private static void readField(Packet packet, Method field, byte[] bytes) {
        try {
            field.setAccessible(true);
            if (field.invoke(packet) instanceof Collection<?> values) {
                values.forEach(String::valueOf);
            }
        } catch (InvocationTargetException thrown) {
            assertThat(thrown.getCause())
                    .as("%s of %s", field, Arrays.toString(bytes))
                    .isInstanceOfAny(IllegalStateException.class, IllegalArgumentException.class);
        } catch (IllegalAccessException thrown) {
            throw new AssertionError(thrown);
        }
    }

    private static List<PacketType<?>> types() {
        List<PacketType<?>> types = new ArrayList<>();
        types.addAll(Handshake.Serverbound.types());
        types.addAll(Status.Clientbound.types());
        types.addAll(Status.Serverbound.types());
        types.addAll(Login.Clientbound.types());
        types.addAll(Login.Serverbound.types());
        types.addAll(Configuration.Clientbound.types());
        types.addAll(Configuration.Serverbound.types());
        types.addAll(Play.Clientbound.types());
        types.addAll(Play.Serverbound.types());
        return types;
    }
}
