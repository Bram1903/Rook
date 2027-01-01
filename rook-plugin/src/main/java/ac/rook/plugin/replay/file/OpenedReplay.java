/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.file;

import ac.rook.api.replay.RookReplayFailure;
import ac.rook.core.config.message.Message;
import ac.rook.core.replay.scene.join.SceneJoin;
import ac.rook.core.replay.scene.shared.SharedReplay;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.plugin.replay.entry.ReplayDenial;
import ac.rook.protocol.user.ProtocolUser;
import net.kyori.adventure.text.Component;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public sealed interface OpenedReplay {

    void stop();

    record Ready(SharedReplay replay, ReplayJoins joins, Path file, List<Component> remarks) implements OpenedReplay {

        public String player() {
            return replay.source().info().player();
        }

        public String release() {
            return replay.source().info().release().name();
        }

        // empty where a client of their release cannot watch it
        public Optional<SceneJoin> joinOf(ProtocolUser guest) {
            return joins.of(replay.source(), guest);
        }

        public ViewedReplay forHost() {
            return new ViewedReplay(replay.host(), replay, file, player(), true);
        }

        public ViewedReplay forGuest(ShownReplay shown) {
            return new ViewedReplay(shown, replay, file, player(), false);
        }

        @Override
        public void stop() {
            replay.stop();
        }
    }

    record Failed(ReplayDenial denial) implements OpenedReplay {

        static Failed of(RookReplayFailure failure, Message message, String... placeholders) {
            return new Failed(ReplayDenial.of(failure, message, placeholders));
        }

        @Override
        public void stop() {}
    }
}
