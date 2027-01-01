/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet;

import ac.rook.core.PlaySession;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.input.Input;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PacketChecksAllocationTest {

    private static final int TICKS = 10_000;
    private static final int ROUNDS = 3;
    private static final int TARGET = 5;

    private final com.sun.management.ThreadMXBean threads =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    private final PacketSession session = new PacketSession(Release.V26_4);

    @Test
    void aTickOfVanillaPacketsAllocatesNothing() {
        session.send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        session.session().sendToClient(Play.Clientbound.ADD_ENTITY, add -> {
            add.entityId(TARGET);
            add.uuid(new UUID(3, TARGET));
            add.entityType(EntityType.ZOMBIE);
            add.position(Vector3d.of(2.5, 64.0, 0.5));
            add.rotation(new Rotation(0.0F, 0.0F));
            add.motion(Vector3d.of(0.0, 0.0, 0.0));
        });
        RookPlayer player = session.player();
        List<ServerboundPacket> tick = vanillaTick();
        for (int warm = 0; warm < 20_000; warm++) {
            send(player, tick, warm);
        }
        long least = Long.MAX_VALUE;
        for (int round = 0; round < ROUNDS; round++) {
            long before = threads.getCurrentThreadAllocatedBytes();
            for (int each = 0; each < TICKS; each++) {
                send(player, tick, each);
            }
            least = Math.min(least, threads.getCurrentThreadAllocatedBytes() - before);
        }

        assertThat(least / TICKS).isZero();
    }

    private static void send(RookPlayer player, List<ServerboundPacket> tick, long nanos) {
        for (int index = 0; index < tick.size(); index++) { // an iterator would be counted too
            ServerboundPacket packet = tick.get(index);
            if (Play.Serverbound.CLIENT_TICK_END.equals(packet.type())) {
                player.checks().tickEnd(nanos);
            }
            player.checks().packet(packet, nanos);
        }
    }

    private List<ServerboundPacket> vanillaTick() {
        PlaySession play = session.session();
        return List.of(
                play.packet(Play.Serverbound.SET_CARRIED_ITEM, slot -> slot.slot(1)),
                play.packet(Play.Serverbound.ATTACK, attack -> attack.entityId(TARGET)),
                play.packet(Play.Serverbound.PUNCH, _ -> {}),
                play.packet(Play.Serverbound.USE_ITEM, use -> {
                    use.hand(InteractionHand.MAIN_HAND);
                    use.rotation(new Rotation(0.0F, 0.0F));
                }),
                play.packet(Play.Serverbound.PLAYER_INPUT, input -> input.input(Input.EMPTY)),
                play.packet(Play.Serverbound.MOVE_PLAYER_POS, move -> {
                    move.position(Vector3d.of(0.5, 64.0, 0.5));
                    move.onGround(true);
                }),
                play.packet(Play.Serverbound.CLIENT_TICK_END, _ -> {}));
    }
}
