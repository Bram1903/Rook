/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.replay;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.gui.GuiText;
import ac.rook.core.config.message.gui.record.ReplayInviteGuiText;
import ac.rook.plugin.replay.guest.Invitations;
import ac.rook.plugin.replay.guest.PossibleGuest;
import ac.rook.plugin.staff.command.replay.ReplayCommand;
import ac.rook.plugin.staff.gui.view.Click;
import ac.rook.plugin.staff.gui.view.Gui;
import ac.rook.plugin.staff.gui.view.Pages;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.Slot;
import ac.rook.plugin.staff.gui.view.slot.Slots;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

final class InviteGui implements Gui<List<PossibleGuest>> {

    private final Invitations invitations;
    private final Player host;
    private final Pages pages = new Pages();

    InviteGui(Invitations invitations, Player host) {
        this.invitations = invitations;
        this.host = host;
    }

    @Override
    public String permission() {
        return ReplayCommand.PERMISSION;
    }

    @Override
    public Component title(GuiText text) {
        return Placeholders.message(text.replayInvite().title());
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
    public List<PossibleGuest> load() {
        return invitations.possibleGuests(host);
    }

    @Override
    public void show(List<PossibleGuest> players, Slots slots) {
        ReplayInviteGuiText text = slots.text().replayInvite();
        long watching = players.stream()
                .filter(player -> player.state() == PossibleGuest.State.WATCHING)
                .count();
        slots.subject(Icon.of(Material.NAME_TAG, text.name()).line(text.count(), "count", Long.toString(watching)));
        slots.list(players, pages, text.nobody(), player -> slot(player, text));
    }

    private Slot slot(PossibleGuest player, ReplayInviteGuiText text) {
        Message state = switch (player.state()) {
            case WATCHING -> text.watching();
            case INVITED -> text.invited();
            case FREE -> text.free();
            case BUSY -> text.busy();
            case UNSUPPORTED -> text.unsupported();
        };
        Slot slot = Slot.of(Icon.headOf(player.uuid(), text.player(), "player", player.name())
                .line(state)
                .glowing(player.state() == PossibleGuest.State.WATCHING));
        return player.state() == PossibleGuest.State.FREE ? slot.onClick(click -> invite(click, player)) : slot;
    }

    private void invite(Click click, PossibleGuest player) {
        Player guest = host.getServer().getPlayer(player.uuid());
        if (guest != null) {
            host.sendMessage(invitations.invite(host, guest));
        }
        click.refresh();
    }
}
