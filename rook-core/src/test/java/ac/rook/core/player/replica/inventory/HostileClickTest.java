/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory;

import ac.rook.core.player.replica.inventory.menu.OpenMenu;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.text.ItemLore;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

class HostileClickTest {

    private static final int SLOT = InventorySession.HOTBAR;
    private static final int CHEST_SLOTS = 63;
    private static final List<Text> LONG_LORE = Collections.nCopies(64, Text.literal("x".repeat(900)));

    static List<Release> releases() {
        return List.of(Release.V1_21_4, Release.V1_21_11, Release.V26_4);
    }

    @ParameterizedTest
    @MethodSource("releases")
    @Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void aBundleTakesOnlyWhatFits(Release release) {
        InventorySession session = new InventorySession(release);
        ItemStack bundle = session.stack(ItemType.RED_BUNDLE, 1);
        session.receive(session.setSlot(0, SLOT, bundle));
        HashedStack filled = filled(release, bundle);
        click(session, session.described(bundle), session.described(bundle));
        for (int click = 0; click < 40; click++) {
            click(session, filled, HashedStack.EMPTY);
            click(session, filled, filled);
            click(session, HashedStack.EMPTY, filled);
            click(session, filled, HashedStack.EMPTY);
            click(session, filled, filled);
        }
        assertThat(session.session().closed()).isNull();
    }

    @ParameterizedTest
    @MethodSource("releases")
    @Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void aChestOfDifferentStacksStaysCheap(Release release) {
        InventorySession session = new InventorySession(release);
        ItemStack sword = session.stack(ItemType.DIAMOND_SWORD, 1);
        ItemStack described = sword.with(DataComponentType.LORE, ItemLore.of(LONG_LORE));
        session.receive(session.openChest(1));
        Map<Integer, HashedStack> changed = new HashMap<>();
        for (int slot = 0; slot < CHEST_SLOTS; slot++) {
            session.receive(session.setSlot(1, slot, described.with(DataComponentType.DAMAGE, slot + 1)));
            changed.put(slot, used(release, sword));
        }
        for (int click = 0; click < 400; click++) {
            click(session, 1, click % CHEST_SLOTS, changed, used(release, sword));
        }
        assertThat(session.session().closed()).isNull();
        assertThat(session.inventory().menus().menu(1).slot(0).possibleCount()).isEqualTo(CHEST_SLOTS);
    }

    @ParameterizedTest
    @MethodSource("releases")
    void aSlotNamedWithAStackNoSlotHasKeepsItsOwn(Release release) {
        InventorySession session = new InventorySession(release);
        ItemStack stone = session.stack(ItemType.STONE, 8);
        session.receive(session.openChest(1));
        session.receive(session.setSlot(1, 5, stone));
        session.receive(session.setSlot(1, 6, stone));
        boolean hashed = release.isAtLeast(Release.V1_21_5);
        HashedStack other = hashed ? HashedStack.of(ItemType.DIRT, 4) : HashedStack.of(session.stack(ItemType.DIRT, 4));
        HashedStack taken = hashed ? HashedStack.of(stone.type(), 8) : HashedStack.of(stone);

        click(session, 1, 6, Map.of(5, other, 6, HashedStack.EMPTY), taken);

        OpenMenu chest = Objects.requireNonNull(session.inventory().menus().menu(1));
        assertThat(chest.slot(5).possible(0)).isEqualTo(stone);
        assertThat(chest.slot(6).possible(0).isEmpty()).isTrue();
        assertThat(chest.carried().possible(0)).isEqualTo(stone);
    }

    // a sword no slot has, of which only the item is known
    private static HashedStack used(Release release, ItemStack sword) {
        return release.isAtLeast(Release.V1_21_5)
                ? HashedStack.of(sword.type(), 1)
                        .withAddedComponents(Map.of(DataComponentType.DAMAGE, 1, DataComponentType.LORE, 1))
                : HashedStack.of(sword.with(DataComponentType.DAMAGE, 500));
    }

    @ParameterizedTest
    @MethodSource("releases")
    void aComponentIsDecodedOnce(Release release) {
        InventorySession session = new InventorySession(release);
        ItemStack named = session.stack(ItemType.DIAMOND_SWORD, 1)
                .with(DataComponentType.LORE, ItemLore.of(List.of(Text.literal("line"))));
        session.receive(session.setSlot(0, SLOT, named));
        ItemStack held = session.inventory().menu().slot(SLOT).possible(0);

        assertThat(held).isEqualTo(named);
        assertThat(held.get(DataComponentType.LORE)).isSameAs(held.get(DataComponentType.LORE));
    }

    // a bundle of which the client says that something is in it
    private static HashedStack filled(Release release, ItemStack bundle) {
        return release.isAtLeast(Release.V1_21_5)
                ? HashedStack.of(bundle.type(), 1).withAddedComponents(Map.of(DataComponentType.BUNDLE_CONTENTS, 1))
                : HashedStack.of(bundle.with(DataComponentType.DAMAGE, 5));
    }

    private static void click(InventorySession session, HashedStack left, HashedStack carried) {
        click(session, 0, SLOT, Map.of(SLOT, left), carried);
    }

    private static void click(
            InventorySession session,
            int containerId,
            int slot,
            Map<Integer, HashedStack> changed,
            HashedStack carried) {
        session.send(Play.Serverbound.CONTAINER_CLICK, (ContainerClick packet) -> {
            packet.containerId(containerId);
            packet.slot(slot);
            packet.button(0);
            packet.containerInput(ContainerInput.PICKUP);
            packet.changedSlots(changed);
            packet.carriedItem(carried);
        });
    }
}
