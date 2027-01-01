/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.guest;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.command.replay.ReplayInviteText;
import ac.rook.core.config.message.command.replay.ReplayText;
import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.plugin.replay.entry.ReplayEntry;
import ac.rook.plugin.replay.file.OpenedReplay;
import ac.rook.plugin.runtime.Services;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class Invitations {

    private final Services rook;
    private final ReplayEntry entry;
    private final HostedReplays hosted;

    public Invitations(Services rook, ReplayEntry entry, HostedReplays hosted) {
        this.rook = rook;
        this.entry = entry;
        this.hosted = hosted;
    }

    // returns the message for the host
    public Component invite(Player host, Player guest) {
        ReplayText replay = rook.config().current().messages().command().replay();
        Optional<OpenedReplay.Ready> watched = hosted.of(host.getUniqueId());
        if (watched.isEmpty()) {
            return Placeholders.message(entry.watches(host) ? replay.onlyHost() : replay.notWatching());
        }
        ReplayInviteText text = replay.invite();
        return switch (state(host, guest)) {
            case WATCHING, BUSY -> message(text.busy(), guest);
            case INVITED -> message(text.already(), guest);
            case UNSUPPORTED -> message(text.unsupported(), guest);
            case FREE -> {
                if (!canWatch(guest, watched.get())) {
                    yield message(text.unsupported(), guest);
                }
                send(host, guest);
                yield message(text.sent(), guest);
            }
        };
    }

    // everybody online but the host, with those who watch first
    public List<PossibleGuest> possibleGuests(Player host) {
        Server server = rook.plugin().getServer();
        return server.getOnlinePlayers().stream()
                .filter(player -> !player.equals(host) && shown(player, host))
                .map(player -> new PossibleGuest(player.getUniqueId(), player.getName(), state(host, player)))
                .sorted(Comparator.comparing(PossibleGuest::state)
                        .thenComparing(PossibleGuest::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    // Rook hides everybody who watches a replay
    private boolean shown(Player player, Player host) {
        return host.canSee(player) || entry.watches(player);
    }

    private PossibleGuest.State state(Player host, Player guest) {
        if (hosted.watches(guest.getUniqueId(), host.getUniqueId())) {
            return PossibleGuest.State.WATCHING;
        }
        if (guest.equals(host) || entry.watches(guest)) {
            return PossibleGuest.State.BUSY;
        }
        if (entry.watcher(guest).isEmpty()) {
            return PossibleGuest.State.UNSUPPORTED;
        }
        return hosted.invites().open(host.getUniqueId(), guest.getUniqueId())
                ? PossibleGuest.State.INVITED
                : PossibleGuest.State.FREE;
    }

    private boolean canWatch(Player guest, OpenedReplay.Ready replay) {
        return entry.watcher(guest)
                .flatMap(watcher -> replay.joinOf(watcher.user()))
                .isPresent();
    }

    private void send(Player host, Player guest) {
        hosted.invites().send(host.getUniqueId(), guest.getUniqueId());
        updateCommands(guest, 1);
        updateCommands(guest, (Invites.STORED.toSeconds() + 1) * TickRate.TICKS_PER_SECOND);
        guest.sendMessage(message(text().received(), host)
                .hoverEvent(Placeholders.message(text().details(), "seconds", Long.toString(Invites.OPEN.toSeconds())))
                .clickEvent(ClickEvent.runCommand("/rook replay join " + host.getName())));
    }

    // a client confirms before it runs a command it does not know
    private void updateCommands(Player guest, long ticks) {
        guest.getScheduler().runDelayed(rook.plugin(), _ -> guest.updateCommands(), null, ticks);
    }

    private static Component message(Message message, Player player) {
        return Placeholders.message(message, "player", player.getName());
    }

    private ReplayInviteText text() {
        return rook.config().current().messages().command().replay().invite();
    }
}
