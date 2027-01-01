/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.type;

import ac.rook.core.check.Check;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.PickTargets;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.type.PacketTypes;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PacketTypesTest {

    @Test
    void everyCheckNamesThePacketsItReads() {
        for (RegisteredCheck registered : CheckRegistry.standard().checks()) {
            Check check = registered.factory().get();
            if (check instanceof PacketCheck<?> packetCheck) {
                assertThat(PacketReads.of(packetCheck))
                        .as(check.getClass().getSimpleName())
                        .allMatch(packetCheck.packetTypes()::contains);
            }
        }
    }

    @Test
    void readsTheCheckAndWhatItCalls() {
        assertThat(PacketReads.of(new Forgetful()))
                .containsExactlyInAnyOrder(
                        Play.Serverbound.USE_ITEM, Play.Serverbound.USE_ITEM_ON, Play.Serverbound.PLAYER_ACTION);
    }

    private static final class Forgetful implements PacketCheck<ServerboundPacket> {

        @Override
        public PacketTypes<ServerboundPacket> packetTypes() {
            return PacketTypes.of(Play.Serverbound.USE_ITEM);
        }

        @Override
        public void packet(RookPlayer player, ServerboundPacket packet) {
            if (packet instanceof UseItem || PickTargets.block(packet) != PickTargets.NO_BLOCK) {
                flag(player);
            }
        }
    }
}
