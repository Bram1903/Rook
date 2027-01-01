/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client;

import ac.rook.core.PlaySession;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.world.SentContext;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OperatorHistoryTest {

    private final PlaySession session = new PlaySession(Release.V26_2);
    private final OperatorHistory history = session.player().operatorHistory();

    @Test
    void anUnknownEventMakesNobodyOperator() {
        event(null);
        assertThat(history.everGamemaster()).isFalse();
    }

    @Test
    void anOperatorStaysOneAfterAnUnknownEvent() {
        event(EntityEvent.Type.PERMISSION_LEVEL_GAMEMASTERS);
        event(null);
        assertThat(history.everGamemaster()).isTrue();
    }

    private void event(EntityEvent.@Nullable Type type) {
        RookPlayer player = session.player();
        EntityEvent packet = session.packet(Play.Clientbound.ENTITY_EVENT, event -> {
            event.entityId(player.user().entityId());
            event.event(type);
        });
        history.entityEvent(packet, SentContext.SENT);
    }
}
