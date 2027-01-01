/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.stack;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.data.ProtocolTables;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.IntTag;
import ac.rook.protocol.nbt.tag.StringTag;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.codec.ItemStackCodecs;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.book.Filterable;
import ac.rook.protocol.world.item.component.value.book.WrittenBookContent;
import ac.rook.protocol.world.item.component.value.container.BundleContents;
import ac.rook.protocol.world.item.component.value.text.ItemLore;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.zip.CRC32C;

import static org.assertj.core.api.Assertions.assertThat;

class LongValueTest {
    private static final String LONG = "a line long enough to be compared by its hash and not by its bytes, ".repeat(4);
    private static final ItemStackCodecs STACKS = new ItemStackCodecs();
    private static final ItemType WRITTEN_BOOK = new ItemType(Identifier.parse("minecraft:written_book"));
    private static final ItemType BUNDLE = new ItemType(Identifier.parse("minecraft:bundle"));

    @Test
    void aLongValueSentInAnotherOrderIsTheSame() {
        for (Release release : Release.all()) {
            GameData data = HeadlessProtocol.data(release);
            Codec<ItemStack> codec = STACKS.optional().on(ids(data));
            ItemStack read = sentAgain(codec, filled(data, tag("first", "second")));
            ItemStack inAnotherOrder = sentAgain(codec, filled(data, tag("second", "first")));

            assertThat(bytes(codec, read)).isNotEqualTo(bytes(codec, inAnotherOrder));
            assertThat(read).isEqualTo(inAnotherOrder).hasSameHashCodeAs(inAnotherOrder);
            assertThat(inAnotherOrder).isEqualTo(sentAgain(codec, read));
        }
    }

    @Test
    void longValuesThatDifferAtTheirEndDiffer() {
        for (Release release : Release.all()) {
            GameData data = HeadlessProtocol.data(release);
            Codec<ItemStack> codec = STACKS.optional().on(ids(data));
            ItemStack sword = Objects.requireNonNull(data.itemStack(ItemType.DIAMOND_SWORD, 1));
            ItemStack one = sentAgain(codec, sword.with(DataComponentType.LORE, lore("one")));
            ItemStack other = sentAgain(codec, sword.with(DataComponentType.LORE, lore("other")));

            assertThat(one).isNotEqualTo(other);
            assertThat(one.isSameItemSameComponents(other)).isFalse();
            assertThat(sentAgain(codec, one)).isNotEqualTo(sentAgain(codec, other));
            assertThat(one).isEqualTo(sentAgain(codec, sword.with(DataComponentType.LORE, lore("one"))));
        }
    }

    @Test
    void longValuesThatHashAlikeAndDifferDiffer() {
        assertThat(lore("Aa")).isNotEqualTo(lore("BB")).hasSameHashCodeAs(lore("BB"));
        for (Release release : Release.all()) {
            GameData data = HeadlessProtocol.data(release);
            Codec<ItemStack> codec = STACKS.optional().on(ids(data));
            ItemStack sword = Objects.requireNonNull(data.itemStack(ItemType.DIAMOND_SWORD, 1));
            ItemStack one = sentAgain(codec, sword.with(DataComponentType.LORE, lore("Aa")));
            ItemStack other = sentAgain(codec, sword.with(DataComponentType.LORE, lore("BB")));

            assertThat(one).isNotEqualTo(other);
            assertThat(other).isNotEqualTo(one);
            assertThat(one).isNotEqualTo(sentAgain(codec, other));
            assertThat(one).isEqualTo(sentAgain(codec, one));
        }
    }

    // CRC32C is linear, so a number in a tag can be chosen to give its bytes the checksum of any other value
    @Test
    void aValueWithTheChecksumOfAnotherIsNotTakenForIt() {
        GameData data = HeadlessProtocol.data(Release.all().getLast());
        Codec<ItemStack> codec = STACKS.optional().on(ids(data));
        ItemStack sword = Objects.requireNonNull(data.itemStack(ItemType.DIAMOND_SWORD, 1));
        ItemStack one = numbered(sword, 0, "first", "second");
        ItemStack inAnotherOrder = numbered(sword, 0, "second", "first");
        int wanted = checksum(codec, inAnotherOrder);
        int base = checksum(codec, numbered(sword, 0, "first", "forged"));
        int[] changes = new int[Integer.SIZE];
        for (int bit = 0; bit < Integer.SIZE; bit++) {
            changes[bit] = checksum(codec, numbered(sword, 1 << bit, "first", "forged")) ^ base;
        }
        ItemStack forged = numbered(sword, solved(changes, wanted ^ base), "first", "forged");

        assertThat(checksum(codec, forged)).isEqualTo(wanted);
        assertThat(sentAgain(codec, one)).isNotEqualTo(sentAgain(codec, forged));
        assertThat(sentAgain(codec, one)).isEqualTo(sentAgain(codec, inAnotherOrder));
        assertThat(sentAgain(codec, inAnotherOrder)).isEqualTo(sentAgain(codec, one));
    }

    private static ItemStack numbered(ItemStack sword, int number, String first, String second) {
        CompoundTag tag = CompoundTag.builder()
                .put("number", new IntTag(number))
                .put(first, new StringTag(LONG))
                .put(second, new StringTag(LONG))
                .build();
        return sword.with(DataComponentType.CUSTOM_DATA, tag);
    }

    private static int checksum(Codec<ItemStack> codec, ItemStack stack) {
        CRC32C checksum = new CRC32C();
        checksum.update(bytes(codec, stack));
        return (int) checksum.getValue();
    }

    // the numbers whose changes to the checksum add up to the wanted one, by elimination over its 32 bits
    private static int solved(int[] changes, int wanted) {
        int[] rows = changes.clone();
        int[] numbers = new int[Integer.SIZE];
        int left = wanted;
        int number = 0;
        for (int bit = 0; bit < Integer.SIZE; bit++) {
            numbers[bit] = 1 << bit;
        }
        for (int high = Integer.SIZE - 1; high >= 0; high--) {
            int pivot = leading(rows, high);
            if (pivot < 0) {
                continue;
            }
            reduce(rows, numbers, pivot, high);
            if ((left >>> high & 1) != 0) {
                left ^= rows[pivot];
                number ^= numbers[pivot];
            }
        }
        return number;
    }

    private static int leading(int[] rows, int high) {
        for (int row = 0; row < rows.length; row++) {
            if (rows[row] != 0 && Integer.SIZE - 1 - Integer.numberOfLeadingZeros(rows[row]) == high) {
                return row;
            }
        }
        return -1;
    }

    private static void reduce(int[] rows, int[] numbers, int pivot, int high) {
        for (int row = 0; row < rows.length; row++) {
            if (row != pivot && (rows[row] >>> high & 1) != 0) {
                rows[row] ^= rows[pivot];
                numbers[row] ^= numbers[pivot];
            }
        }
    }

    private static ItemStack filled(GameData data, CompoundTag tag) {
        ItemStack sword = Objects.requireNonNull(data.itemStack(ItemType.DIAMOND_SWORD, 1))
                .with(DataComponentType.CUSTOM_NAME, Text.literal(LONG))
                .with(DataComponentType.LORE, lore("end"))
                .with(DataComponentType.CUSTOM_DATA, tag);
        ItemStack book = Objects.requireNonNull(data.itemStack(WRITTEN_BOOK, 1))
                .with(DataComponentType.WRITTEN_BOOK_CONTENT, book());
        return Objects.requireNonNull(data.itemStack(BUNDLE, 1))
                .with(DataComponentType.BUNDLE_CONTENTS, new BundleContents(List.of(sword, book)))
                .with(DataComponentType.CUSTOM_DATA, tag);
    }

    private static ItemLore lore(String end) {
        return new ItemLore(List.of(Text.literal(LONG), Text.literal(LONG + end)));
    }

    private static WrittenBookContent book() {
        Filterable<Text> page = new Filterable<>(Text.literal(LONG), null);
        return new WrittenBookContent(new Filterable<>("title", null), "author", 0, Collections.nCopies(3, page), true);
    }

    private static CompoundTag tag(String first, String second) {
        return CompoundTag.builder()
                .put(first, new StringTag(LONG))
                .put(second, new StringTag(LONG))
                .build();
    }

    private static ItemStack sentAgain(Codec<ItemStack> codec, ItemStack stack) {
        return codec.decode(Buffer.wrap(bytes(codec, stack)), 0);
    }

    private static byte[] bytes(Codec<ItemStack> codec, ItemStack stack) {
        Buffer buffer = new Buffer();
        return buffer.copy(0, codec.encode(buffer, 0, stack));
    }

    private static ProtocolIds ids(GameData data) {
        ProtocolTables tables = data.tables();
        return new ProtocolIds(
                tables.protocol(),
                data.registries(),
                tables.blocks(),
                tables.components(),
                tables.entityData(),
                tables.paletteBits());
    }
}
