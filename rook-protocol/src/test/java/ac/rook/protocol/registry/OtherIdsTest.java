/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.data.ProtocolTables;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.registry.holder.HolderSet;
import ac.rook.protocol.registry.holder.HolderSetCodecByProtocol;
import ac.rook.protocol.registry.packed.PackedRegistry;
import ac.rook.protocol.registry.packed.PackedRegistryEntry;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocols;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.transformer.BlockTransformer;
import ac.rook.protocol.world.damage.DamageType;
import ac.rook.protocol.world.entity.data.packed.PackedItem;
import ac.rook.protocol.world.entity.data.packed.PackedItemList;
import ac.rook.protocol.world.entity.data.serializer.SerializerCodecs;
import ac.rook.protocol.world.entity.data.value.EntityDataCodecs;
import ac.rook.protocol.world.entity.variant.cat.CatVariant;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.codec.ItemStackCodecs;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.enchantment.ItemEnchantments;
import ac.rook.protocol.world.item.enchantment.Enchantment;
import ac.rook.protocol.world.level.biome.Biome;
import ac.rook.protocol.world.level.chunk.column.SectionBlob;
import ac.rook.protocol.world.level.chunk.section.BiomesByEntry;
import ac.rook.protocol.world.level.chunk.section.MutableSection;
import ac.rook.protocol.world.level.chunk.section.SectionFormat;
import ac.rook.protocol.world.level.chunk.section.SectionFormats;
import ac.rook.protocol.world.level.chunk.section.SectionView;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

class OtherIdsTest {

    private static final List<RegistryKey<?>> SENT_WITH_DEFAULTS = List.of(
            Registries.BLOCK_TRANSFORMER,
            Registries.DAMAGE_TYPE,
            Registries.ENCHANTMENT,
            Registries.INSTRUMENT,
            Registries.JUKEBOX_SONG,
            Registries.TRIM_MATERIAL);

    private final Protocols protocols = Protocols.load(getClass().getClassLoader());

    @Test
    void anItemHasTheSameEnchantments() {
        for (Release release : Release.all()) {
            GameData data = HeadlessProtocol.data(release);
            Codec<ItemStack> from = new ItemStackCodecs().optional().on(ids(data));
            Codec<ItemStack> to = new ItemStackCodecs().optional().on(ids(turned(data, Registries.ENCHANTMENT)));
            Enchantment first =
                    data.registries().registry(Registries.ENCHANTMENT).entries().getFirst();
            ItemStack sword = Objects.requireNonNull(data.itemStack(ItemType.DIAMOND_SWORD, 1));
            Buffer sent =
                    bytes(from, sword.with(DataComponentType.ENCHANTMENTS, ItemEnchantments.of(Map.of(first, 3))));

            ItemStack read = from.decode(sent, 0);

            assertThat(to.decode(bytes(to, read), 0).get(DataComponentType.ENCHANTMENTS))
                    .isEqualTo(read.get(DataComponentType.ENCHANTMENTS));
            assertThat(to.decode(sent, 0)).isNotEqualTo(read);
        }
    }

    @Test
    void anItemGoesWithoutAnEnchantmentThatIsMissing() {
        for (Release release : Release.all()) {
            GameData data = HeadlessProtocol.data(release);
            List<Enchantment> all =
                    data.registries().registry(Registries.ENCHANTMENT).entries();
            GameData fewer = with(data, Registries.ENCHANTMENT, all.subList(1, all.size()));
            Codec<ItemStack> to = new ItemStackCodecs().optional().on(ids(fewer));
            ItemStack sword = Objects.requireNonNull(data.itemStack(ItemType.DIAMOND_SWORD, 1))
                    .with(
                            DataComponentType.ENCHANTMENTS,
                            ItemEnchantments.of(Map.of(all.getFirst(), 3, all.getLast(), 2)));

            ItemStack read = to.decode(bytes(to, sword), 0);

            assertThat(Objects.requireNonNull(read.get(DataComponentType.ENCHANTMENTS))
                            .levels())
                    .isEqualTo(Map.of(all.getLast(), 2));
        }
    }

    @Test
    void anItemHasTheSameDefaults() {
        for (Release release : Release.all()) {
            GameData data = HeadlessProtocol.data(release);
            GameData turned = turned(data, SENT_WITH_DEFAULTS);
            for (ItemType item : data.registries().registry(Registries.ITEM).entries()) {
                ItemStack stack = Objects.requireNonNull(data.itemStack(item, 1));
                ItemStack other = Objects.requireNonNull(turned.itemStack(item, 1));

                assertThat(other).as("%s in %s", item, release).isEqualTo(stack);
            }
        }
    }

    // ViaVersion sends a 26.3 client on an older server no honeycomb, so a shovel has another id than in the release
    @Test
    void aShovelHasItsTransformerWhereTheServerSentFewer() {
        GameData data = HeadlessProtocol.data(Release.V26_4);
        List<BlockTransformer> sent = new ArrayList<>(
                data.registries().registry(Registries.BLOCK_TRANSFORMER).entries());
        assertThat(sent.removeIf(entry -> entry.identifier().path().equals("honeycomb")))
                .isTrue();
        GameData fewer = with(data, Registries.BLOCK_TRANSFORMER, sent);
        ItemStack shovel = Objects.requireNonNull(fewer.itemStack(ItemType.DIAMOND_SHOVEL, 1));

        BlockTransformer transformer = Objects.requireNonNull(shovel.get(DataComponentType.BLOCK_TRANSFORMER));

        assertThat(transformer.identifier().path()).isEqualTo("shovel");
    }

    @Test
    void anAnimalHasTheFirstLookForOneThatIsMissing() {
        for (Release release : Release.all()) {
            GameData data = HeadlessProtocol.data(release);
            List<CatVariant> cats =
                    data.registries().registry(Registries.CAT_VARIANT).entries();
            GameData fewer = with(data, Registries.CAT_VARIANT, List.of(cats.get(1)));
            EntityDataCodecs from = new EntityDataCodecs(ids(data), new SerializerCodecs());
            EntityDataCodecs to = new EntityDataCodecs(ids(fewer), new SerializerCodecs());
            Buffer sent = new Buffer();
            sent.putByte(0, 3);
            PackedItem item = new PackedItem(0, from.serializers().id("CAT_VARIANT"), sent, 0, 1);

            PackedItem written = from.sentTo(to, new PackedItemList(List.of(item), null))
                    .items()
                    .getFirst();

            assertThat(written.bytes().byteAt(written.start())).isZero();
        }
    }

    @Test
    void anAnimalHasTheSameLook() {
        for (Release release : Release.all()) {
            GameData data = HeadlessProtocol.data(release);
            EntityDataCodecs from = new EntityDataCodecs(ids(data), new SerializerCodecs());
            EntityDataCodecs to =
                    new EntityDataCodecs(ids(turned(data, Registries.CAT_VARIANT)), new SerializerCodecs());
            int serializer = from.serializers().id("CAT_VARIANT");
            int cats = data.registries().registry(Registries.CAT_VARIANT).size();
            assertThat(cats).isGreaterThan(1);
            for (int id = 0; id < cats; id++) {
                Buffer sent = new Buffer();
                sent.putByte(0, id);
                PackedItem item = new PackedItem(0, serializer, sent, 0, 1);

                PackedItem written = from.sentTo(to, new PackedItemList(List.of(item), null))
                        .items()
                        .getFirst();

                assertThat(written.bytes().byteAt(written.start())).isEqualTo((byte) (cats - 1 - id));
            }
        }
    }

    @Test
    void aChunkHasTheSameBiomesAndPlainsForOneThatIsMissing() {
        for (Release release : Release.all()) {
            GameData data = HeadlessProtocol.data(release);
            List<Biome> biomes = data.registries().registry(Registries.BIOME).entries();
            Biome missing = biomes.getFirst();
            List<Biome> known = new ArrayList<>(biomes.reversed());
            known.remove(missing);
            SectionFormat from = new SectionFormats().of(ids(data));
            SectionFormat to = new SectionFormats().of(ids(with(data, Registries.BIOME, known)));
            MutableSection section = MutableSection.empty(from, () -> {});
            for (int x = 0; x < 4; x++) {
                section.biomes().set(x, 1, 2, biomes.get(x));
            }
            Buffer sent = new Buffer();
            int length = section.encode(sent, 0);

            SectionBlob written = new BiomesByEntry(from, to).sections(SectionBlob.copyOf(sent, 0, length));

            SectionView read = new SectionView(to, written.buffer());
            assertThat(read.point(written.buffer(), 0, written.buffer().length()))
                    .isEqualTo(written.buffer().length());
            assertThat(read.biomes().get(0, 1, 2)).isEqualTo(Biome.PLAINS);
            for (int x = 1; x < 4; x++) {
                assertThat(read.biomes().get(x, 1, 2)).isEqualTo(biomes.get(x));
            }
            assertThat(section.in(to).biomes().get(0, 1, 2)).isEqualTo(Biome.PLAINS);
        }
    }

    @Test
    void aMissingDamageTypeIsGeneric() {
        DamageType missing = new DamageType(Identifier.parse("added"));
        for (Release release : Release.all()) {
            ProtocolIds ids = ids(HeadlessProtocol.data(release));
            Codec<DamageType> type = RegistryEntryCodecByProtocol.orMissing(Registries.DAMAGE_TYPE, DamageType.GENERIC)
                    .on(ids);
            Codec<HolderSet<DamageType>> types = new HolderSetCodecByProtocol<>(Registries.DAMAGE_TYPE).on(ids);
            Buffer written = new Buffer();

            type.encode(written, 0, missing);
            assertThat(type.decode(written, 0)).isEqualTo(DamageType.GENERIC);

            types.encode(written, 0, HolderSet.of(List.of(missing, DamageType.GENERIC)));
            assertThat(types.decode(written, 0).entries()).containsExactly(DamageType.GENERIC);
        }
    }

    private GameData turned(GameData data, RegistryKey<?> key) {
        return with(data, key, data.registries().registry(key).entries().reversed());
    }

    private GameData turned(GameData data, List<RegistryKey<?>> keys) {
        GameData turned = data;
        for (RegistryKey<?> key : keys) {
            turned = turned(turned, key);
        }
        return turned;
    }

    private GameData with(GameData data, RegistryKey<?> key, List<? extends RegistryEntry> entries) {
        List<PackedRegistryEntry> packed = new ArrayList<>();
        for (RegistryEntry entry : entries) {
            packed.add(new PackedRegistryEntry(entry.identifier(), null));
        }
        return protocols.withSyncedRegistries(data, List.of(new PackedRegistry(key.identifier(), packed)), List.of());
    }

    private static Buffer bytes(Codec<ItemStack> codec, ItemStack stack) {
        Buffer written = new Buffer();
        codec.encode(written, 0, stack);
        return written;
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
