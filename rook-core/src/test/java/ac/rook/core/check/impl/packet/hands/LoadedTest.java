/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands;

import ac.rook.core.check.impl.packet.PacketSession;
import ac.rook.core.check.impl.packet.hands.action.Loaded;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoadedTest {

    private final PacketSession session = new PacketSession(Release.V1_21_11);

    @Test
    void flagsAUseBehindTheLoadingScreen() {
        use();
        assertThat(session.flags(Loaded.INFO)).isEqualTo(1);
    }

    @Test
    void allowsAUseOnceTheServerClosedTheLoadingScreen() {
        session.serverTick(
                () -> session.session().sendToClient(Play.Clientbound.CONTAINER_CLOSE, close -> close.containerId(1)));
        session.receivePings();
        use();
        assertThat(session.flags(Loaded.INFO)).isZero();
    }

    private void use() {
        session.send(Play.Serverbound.USE_ITEM, use -> {
            use.hand(InteractionHand.MAIN_HAND);
            use.rotation(new Rotation(0.0F, 0.0F));
        });
        session.tickEnd();
    }
}
