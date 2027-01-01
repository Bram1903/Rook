/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.gui.GuiText;
import ac.rook.plugin.staff.command.TestSender;
import ac.rook.plugin.staff.gui.view.Gui;
import ac.rook.plugin.staff.gui.view.Pages;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.Slot;
import ac.rook.plugin.staff.gui.view.slot.Slots;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class GuiRunnerTest {

    private static final int BACK = 0;
    private static final int FIRST = 10;
    private static final int MIDDLE = 22;
    private static final int NEXT_PAGE = 50;
    private static final int NEXT_GUI = 45;
    private static final int PROMPT = 46;
    private static final int DELETE = 47;
    private static final int VIEWERS_INVENTORY = 60;

    private final ConfigHolder config = new ConfigHolder(RookConfig.defaults(CheckRegistry.standard()));
    private final TestSender viewer = TestSender.player("Staff", "gui");
    private final GuiTester tester = new GuiTester(config, viewer);
    private final TestGuiWindow shown = tester.shown();
    private final List<String> done = new ArrayList<>();

    @ParameterizedTest
    @EnumSource(ClickType.class)
    void everyClickIsCancelledInTheGuiAndInTheViewersInventory(ClickType type) {
        tester.open(new Numbers("First", 3));

        assertThat(tester.click(FIRST, type)).isTrue();
        assertThat(tester.click(VIEWERS_INVENTORY, type)).isTrue();
        assertThat(tester.click(-999, type)).isTrue();
        assertThat(tester.drag()).isTrue();
        assertThat(shown.isOpen()).isTrue();
    }

    @Test
    void onlyAMouseClickDoesWhatASlotDoes() {
        tester.open(new Numbers("First", 3));

        tester.click(FIRST, ClickType.NUMBER_KEY);
        tester.click(FIRST, ClickType.DOUBLE_CLICK);
        tester.click(FIRST, ClickType.SWAP_OFFHAND);
        tester.click(FIRST, ClickType.DROP);
        assertThat(done).isEmpty();

        tester.click(FIRST, ClickType.LEFT);
        assertThat(done).containsExactly("clicked 0");
    }

    @Test
    void theFirstSlotGoesBackToTheGuiBeforeAndClosesTheFirst() {
        tester.open(new Numbers("First", 3));
        assertThat(shown.name(BACK)).isEqualTo("Close");

        tester.click(NEXT_GUI, ClickType.LEFT);
        assertThat(shown.title()).isEqualTo("Second");
        assertThat(shown.name(BACK)).isEqualTo("Back");

        tester.click(BACK, ClickType.LEFT);
        assertThat(shown.title()).isEqualTo("First");

        tester.click(BACK, ClickType.LEFT);
        assertThat(shown.isOpen()).isFalse();
    }

    @Test
    void aListTurnsItsPages() {
        tester.open(new Numbers("First", 30));

        tester.click(NEXT_PAGE, ClickType.LEFT);

        assertThat(shown.name(FIRST)).isEqualTo("28");
        assertThat(shown.name(49)).isEqualTo("Page 2 of 2");
    }

    @Test
    void aSlotToConfirmNeedsAShiftClick() {
        tester.open(new Numbers("First", 3));

        assertThat(shown.lore(DELETE)).containsExactly("» Shift click to confirm");
        tester.click(DELETE, ClickType.LEFT);
        assertThat(done).isEmpty();

        tester.click(DELETE, ClickType.SHIFT_LEFT);
        assertThat(done).containsExactly("deleted");
    }

    @Test
    void aPermissionIsReadAgainAtEachClick() {
        tester.open(new Numbers("First", 3));
        viewer.revoke("gui");

        tester.click(FIRST, ClickType.LEFT);

        assertThat(done).isEmpty();
        assertThat(shown.isOpen()).isFalse();
    }

    @Test
    void aPromptGivesTheNextChatMessageAndOpensTheMenuAgain() {
        tester.open(new Numbers("First", 3));

        tester.click(PROMPT, ClickType.LEFT);
        assertThat(shown.isOpen()).isFalse();
        assertThat(viewer.messages()).containsExactly("Name?", "Type cancel to go back");
        assertThat(tester.chat("Steve")).isTrue();

        assertThat(done).containsExactly("typed Steve");
        assertThat(shown.isOpen()).isTrue();
        assertThat(tester.chat("Hello")).isFalse();
    }

    @Test
    void aPromptEndsWithCancelAfterAMinuteAndAsThePlayerLeaves() {
        tester.open(new Numbers("First", 3));
        tester.click(PROMPT, ClickType.LEFT);
        assertThat(tester.chat("cancel")).isTrue();
        assertThat(shown.isOpen()).isTrue();

        tester.click(PROMPT, ClickType.LEFT);
        tester.advanceTo(TimeUnit.SECONDS.toNanos(61));
        assertThat(tester.chat("Hello")).isFalse();

        tester.open(new Numbers("First", 3));
        tester.click(PROMPT, ClickType.LEFT);
        tester.quit();
        assertThat(tester.chat("Hello")).isFalse();
        assertThat(done).isEmpty();
    }

    @Test
    void aMenuAnotherPluginClosedDoesNothingMore() {
        tester.open(new Numbers("First", 3));
        InventoryClickEvent click = shown.click(NEXT_GUI, ClickType.LEFT);

        shown.replace();
        tester.call(click);

        assertThat(click.isCancelled()).isTrue();
        assertThat(shown.isOpen()).isFalse();
    }

    @Test
    void aGuiThatFailsToReadShowsItAndDisablingClosesIt() {
        Numbers numbers = new Numbers("First", -1);
        tester.open(numbers);
        assertThat(shown.name(MIDDLE)).isEqualTo("Failed to load");

        tester.runner().closeAll();
        assertThat(shown.isOpen()).isFalse();
    }

    @Test
    void aLivePageReadsItsValuesEverySecond() {
        Numbers numbers = new Numbers("First", 1);
        tester.open(numbers);
        numbers.count = 2;

        viewer.second();

        assertThat(shown.name(FIRST + 1)).isEqualTo("1");
    }

    private final class Numbers implements Gui<List<Integer>> {

        private final String title;
        private final Pages pages = new Pages();
        private int count;

        private Numbers(String title, int count) {
            this.title = title;
            this.count = count;
        }

        @Override
        public String permission() {
            return "gui";
        }

        @Override
        public Component title(GuiText text) {
            return Component.text(title);
        }

        @Override
        public int rows() {
            return Slots.LIST_ROWS;
        }

        @Override
        public boolean live() {
            return true;
        }

        @Override
        public List<Integer> load() throws IOException {
            if (count < 0) {
                throw new IOException("No numbers");
            }
            return IntStream.range(0, count).boxed().toList();
        }

        @Override
        public void show(List<Integer> numbers, Slots slots) {
            slots.subject(icon("Numbers"));
            slots.list(
                    numbers,
                    pages,
                    Message.of("None"),
                    number -> Slot.of(icon(number.toString())).onClick(_ -> done.add("clicked " + number)));
            slots.set(NEXT_GUI, Slot.of(icon("Next")).onClick(click -> click.open(new Numbers("Second", 1))));
            slots.set(
                    PROMPT,
                    Slot.of(icon("Prompt"))
                            .onClick(click -> click.prompt(Message.of("Name?"), typed -> done.add("typed " + typed))));
            slots.set(DELETE, Slot.of(icon("Delete")).onShiftClick("gui", _ -> done.add("deleted")));
        }

        private static Icon icon(String name) {
            return Icon.of(Material.STONE, Message.of(name));
        }
    }
}
