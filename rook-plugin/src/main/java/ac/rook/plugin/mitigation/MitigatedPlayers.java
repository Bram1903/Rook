/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.recorded.cancel.StoppedAction;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.recording.event.EventType;
import ac.rook.plugin.player.OnlinePlayers;
import ac.rook.plugin.runtime.PacketClock;
import ac.rook.protocol.RookProtocol;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;

public final class MitigatedPlayers {

    private final OnlinePlayers players;
    private final RookProtocol rookProtocol;

    public MitigatedPlayers(OnlinePlayers players, RookProtocol rookProtocol) {
        this.players = players;
        this.rookProtocol = rookProtocol;
    }

    public <E extends Event & Cancellable> void cancelWhileActive(E event, Entity entity, MitigationType type) {
        if (stops(event, entity, type)) {
            event.setCancelled(true);
        }
    }

    public boolean stops(Event event, Entity entity, MitigationType type) {
        RookPlayer player = entity instanceof Player bukkit ? players.of(bukkit) : null;
        if (player == null || !player.mitigations().activeAtServer(type, PacketClock.nanos())) {
            return false;
        }
        record(player, StoppedAction.TYPE, new StoppedAction(type, event.getEventName()));
        return true;
    }

    public boolean sprintResyncDue(Player bukkit) {
        RookPlayer player = players.of(bukkit);
        return player != null && player.packetCancels().sprintResync().due();
    }

    public <E> void record(Player bukkit, EventType<E> type, E event) {
        RookPlayer player = players.of(bukkit);
        if (player != null) {
            record(player, type, event);
        }
    }

    private <E> void record(RookPlayer player, EventType<E> type, E event) {
        long nanos = PacketClock.nanos();
        rookProtocol.execute(player.user(), () -> player.recording().event(type, event, nanos));
    }

    // what the damage of a hit is multiplied by, for both players
    public double damageFactor(Player attacker, Entity target) {
        double dealt = strength(attacker, MitigationType.ATTACK_DAMAGE);
        return target instanceof Player hurt ? dealt / strength(hurt, MitigationType.DEFENSE) : dealt;
    }

    public double strength(Player bukkit, MitigationType type) {
        RookPlayer player = players.of(bukkit);
        return player == null ? 1.0 : player.mitigations().strength(type, PacketClock.nanos());
    }
}
