/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.user.attachment;

import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.headless.direct.DirectOutput;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

class ConnectionAttachmentsTest {

    private static final long WAIT_MILLIS = 1000;

    private final HeadlessProtocol headless = HeadlessProtocol.start(Logger.getLogger("ConnectionAttachmentsTest"));
    private final RookProtocol rook = headless.protocol();
    private final List<String> created = new ArrayList<>();
    private @Nullable Attachment<String> second;

    @Test
    void factoryThatRequiresALaterAttachment() {
        rook.attachAt(UserEvent.CONNECT, user -> create("first with " + user.require(second)));
        second = rook.attachAt(UserEvent.CONNECT, _ -> create("second"));

        headless.connect(Release.V1_21_11, new Output());

        assertThat(created).containsExactly("second", "first with second");
    }

    @Test
    void anotherThreadReadsNothingUntilTheUserHasIt() {
        List<Thread> creators = new ArrayList<>();
        List<Optional<String>> read = new ArrayList<>();
        rook.attachAt(UserEvent.CONNECT, user -> {
            Thread other = new Thread(() -> read.add(Optional.ofNullable(user.get(second))));
            other.start();
            join(other);
            return create("first");
        });
        second = rook.attachConcurrentAt(UserEvent.CONNECT, _ -> {
            creators.add(Thread.currentThread());
            return create("second");
        });

        headless.connect(Release.V1_21_11, new Output());

        assertThat(read).containsExactly(Optional.empty());
        assertThat(creators).containsExactly(Thread.currentThread());
        assertThat(created).containsExactly("first", "second");
    }

    private static void join(Thread thread) {
        try {
            thread.join(WAIT_MILLIS);
        } catch (InterruptedException interrupted) {
            throw new IllegalStateException(interrupted);
        }
    }

    private String create(String name) {
        created.add(name);
        return name;
    }

    private static final class Output implements DirectOutput {
        @Override
        public void clientbound(byte[] packet) {}

        @Override
        public void serverbound(byte[] packet) {}

        @Override
        public void closed(Origin by, @Nullable String reason) {}
    }
}
