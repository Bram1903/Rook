/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.record;

import ac.rook.api.user.RookUser;
import ac.rook.api.user.RookUsers;
import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.gui.GuiText;
import ac.rook.core.config.message.gui.record.RecorderText;
import ac.rook.core.recording.request.RecordingLabel;
import ac.rook.plugin.recording.request.RecordStatus;
import ac.rook.plugin.recording.request.RecordingRequests;
import ac.rook.plugin.staff.command.record.request.StartCommand;
import ac.rook.plugin.staff.gui.view.Click;
import ac.rook.plugin.staff.gui.view.Gui;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.Slot;
import ac.rook.plugin.staff.gui.view.slot.Slots;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

public final class RecordGui implements Gui<RecordValues> {

    public static final String PERMISSION = StartCommand.INFO.permission();

    private static final int UNKNOWN = 11;
    private static final int LEGIT = 13;
    private static final int CHEATING = 15;
    private static final int MITIGATIONS = 28;
    private static final int START = 30;
    private static final int SHADOW = 32;
    private static final int NOTE = 34;
    private static final int END = 40;

    private final RecordingRequests requests;
    private final RookUsers users;
    private final Server server;
    private final LongSupplier clock;
    private final String player;
    private RecordingLabel label = RecordingLabel.UNKNOWN;
    private boolean mitigate;

    public RecordGui(RecordingRequests requests, RookUsers users, Server server, LongSupplier clock, String player) {
        this.requests = requests;
        this.users = users;
        this.server = server;
        this.clock = clock;
        this.player = player;
    }

    @Override
    public String permission() {
        return PERMISSION;
    }

    @Override
    public Component title(GuiText text) {
        return Placeholders.message(text.record().title(), "player", player);
    }

    @Override
    public int rows() {
        return 5;
    }

    @Override
    public boolean live() {
        return true;
    }

    @Override
    public RecordValues load() {
        return new RecordValues(
                requests.status(player, clock.getAsLong()), users.byName(player).map(RookUser::uuid));
    }

    @Override
    public void show(RecordValues values, Slots slots) {
        RecorderText text = slots.text().record();
        boolean online = values.online().isPresent();
        slots.subject(subject(values, text));
        slots.set(UNKNOWN, label(RecordingLabel.UNKNOWN, Material.GRAY_DYE, text.unknown(), text));
        slots.set(LEGIT, label(RecordingLabel.LEGIT, Material.LIME_DYE, text.legit(), text));
        slots.set(CHEATING, label(RecordingLabel.CHEATING, Material.RED_DYE, text.cheating(), text));
        slots.set(MITIGATIONS, mitigations(slots.text()));
        Icon start = Icon.of(Material.REDSTONE_TORCH, text.start()).line(online ? text.startKick() : text.startWait());
        slots.set(START, Slot.of(start).onShiftClick(PERMISSION, closing(this::start)));
        if (online) {
            Icon shadow = Icon.of(Material.ENDER_EYE, text.shadow()).line(text.shadowInfo());
            slots.set(SHADOW, Slot.of(shadow).onShiftClick(PERMISSION, closing(this::shadow)));
        }
        showEnd(values.status(), slots, text);
    }

    private void showEnd(RecordStatus status, Slots slots, RecorderText text) {
        switch (status.state()) {
            case REQUESTED, AUTOMATIC -> {
                Icon note = Icon.of(Material.WRITABLE_BOOK, text.note()).line(text.noteInfo());
                slots.set(
                        NOTE,
                        Slot.of(note).onClick(click -> click.prompt(text.notePrompt(), typed -> note(click, typed))));
                Icon stop = Icon.of(Material.BARRIER, text.stop()).line(text.stopInfo());
                slots.set(
                        END,
                        Slot.of(stop)
                                .onShiftClick(
                                        PERMISSION, closing(click -> requests.stop(by(click), player, online()))));
            }
            case WAITING -> {
                Icon cancel = Icon.of(Material.BARRIER, text.cancel()).line(text.cancelInfo());
                slots.set(
                        END,
                        Slot.of(cancel)
                                .onShiftClick(
                                        PERMISSION, closing(click -> requests.cancel(by(click), player, online()))));
            }
            case NOT_RECORDED -> {}
        }
    }

    private Icon subject(RecordValues values, RecorderText text) {
        Icon icon = Icon.headOf(values.online(), text.name(), "player", player);
        RecordStatus status = values.status();
        Message line = switch (status.state()) {
            case REQUESTED -> text.recorded();
            case AUTOMATIC -> text.everyPlayer();
            case WAITING -> text.waiting();
            case NOT_RECORDED -> text.notRecorded();
        };
        return icon.line(line, "label", status.label().word());
    }

    private Slot label(RecordingLabel each, Material material, Message info, RecorderText text) {
        boolean chosen = label == each;
        Icon icon = Icon.of(material, text.label(), "label", each.word())
                .line(info)
                .gap()
                .line(chosen ? text.chosen() : text.choose())
                .glowing(chosen);
        return Slot.of(icon).onClick(_ -> label = each);
    }

    private Slot mitigations(GuiText text) {
        RecorderText record = text.record();
        List<String> choices =
                List.of(Placeholders.plain(record.mitigationsOn()), Placeholders.plain(record.mitigationsOff()));
        Icon icon = Icon.of(Material.SHIELD, record.mitigations()).choices(choices, mitigate ? 0 : 1, text.controls());
        return Slot.of(icon).onClick(_ -> mitigate = !mitigate);
    }

    private void start(Click click) {
        requests.start(by(click), player, online(), label, mitigate);
    }

    private void shadow(Click click) {
        online().ifPresent(online -> requests.shadow(by(click), online));
    }

    private void note(Click click, String note) {
        online().ifPresent(online -> requests.note(by(click), online, note));
    }

    // closes the GUI, since the reply is in chat and the recording changes a moment later
    private static Consumer<Click> closing(Consumer<Click> run) {
        return click -> {
            run.accept(click);
            click.close();
        };
    }

    private GuiRequester by(Click click) {
        return new GuiRequester(click.viewer(), clock.getAsLong());
    }

    private Optional<Player> online() {
        return Optional.ofNullable(server.getPlayerExact(player));
    }
}
