/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.setback;

import ac.rook.plugin.runtime.PacketClock;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ServerTeleportsTest {

    private final UUID uuid = UUID.randomUUID();
    private final Player player = (Player)
            Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class}, (_, _, _) -> uuid);

    private final ServerTeleports teleports = new ServerTeleports(_ -> number());

    private int sent = 7;

    @Test
    void aTeleportWithoutAnEventCountsFromItsNumber() {
        long tick = tick();
        assertThat(teleports.movedAfter(player, tick)).isFalse();

        sent++;

        assertThat(teleports.movedAfter(player, tick)).isTrue();
    }

    @Test
    void theNextTickHasSeenIt() {
        tick();
        sent++;

        assertThat(teleports.movedAfter(player, tick())).isFalse();
    }

    @Test
    void aSetbackIsNoTeleportOfTheServer() {
        long tick = tick();

        teleports.setBack(player, () -> sent++);

        assertThat(teleports.movedAfter(player, tick)).isFalse();
    }

    @Test
    void aTeleportRightBeforeASetbackIsNotLost() {
        long tick = tick();
        sent++;

        teleports.setBack(player, () -> sent++);

        assertThat(teleports.movedAfter(player, tick)).isTrue();
    }

    private int number() {
        return sent;
    }

    private long tick() {
        long nanos = PacketClock.nanos();
        teleports.follow(player, nanos);
        return nanos;
    }
}
