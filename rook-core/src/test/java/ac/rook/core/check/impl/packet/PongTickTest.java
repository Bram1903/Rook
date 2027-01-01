/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet;

import ac.rook.core.LabelledClient;
import ac.rook.core.PlaySession;
import ac.rook.core.check.impl.packet.connection.PongTick;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.MitigationTrigger;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PongTickTest {

    @Test
    void onlyEverCancelsTheHitOfTheTick() {
        MitigationTrigger trigger = new MitigationTrigger();
        CheckRegistry registry = new CheckRegistry(List.of(new RegisteredCheck(PongTick.INFO, PongTick::new)));
        ConfigHolder config = new ConfigHolder(RookConfig.defaults(registry));
        PlaySession session =
                new PlaySession(Release.V26_4, registry, config, ViolationListener.none(), trigger, trigger, true);
        LabelledClient client = new LabelledClient(session);

        for (int tick = 0; tick < 12; tick++) {
            client.attack(5);
            client.pong(1);
            client.tickEnd();
        }

        assertThat(client.named(session.toServer())).doesNotContain("attack 5").contains("tick end");
        assertThat(trigger.calls()).hasSize(12).containsOnly("event ATTACK_CANCELLED");
    }
}
