/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.event.listen;

import ac.rook.api.check.event.RookFlagEvent;
import ac.rook.api.event.RookEvent;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@Timeout(10)
class AsyncListenerTest {

    private final Plugin plugin = new TestPlugin("Database").plugin();

    @Test
    void hearsTheOutcomeOnAVirtualThreadAndCannotChangeIt() throws Exception {
        ApiSession session = new ApiSession();
        BlockingQueue<String> heard = new LinkedBlockingQueue<>();
        session.api().events().listen(plugin, RookFlagEvent.class).async().subscribe(event -> {
            heard.add(event.cancelled() + " " + Thread.currentThread().isVirtual());
            try {
                event.cancelled(false);
            } catch (IllegalStateException _) {
                heard.add("final");
            }
        });
        session.api().events().subscribe(plugin, RookFlagEvent.class, event -> event.cancelled(true));
        session.join();

        session.tickEnd();

        assertThat(heard.take()).isEqualTo("true true");
        assertThat(heard.take()).isEqualTo("final");
    }

    @Test
    void aFullQueueDropsTheNewestAndTheRestStayInOrder() throws Exception {
        BlockingQueue<RookEvent> heard = new LinkedBlockingQueue<>();
        CountDownLatch first = new CountDownLatch(1);
        CompletableFuture<Void> goOn = new CompletableFuture<>();
        AsyncQueue queue = new AsyncQueue(new ListenerCall(plugin, "Numbered", event -> {
            first.countDown();
            goOn.join();
            heard.add(event);
        }));

        queue.add(new Numbered(0));
        first.await();
        IntStream.rangeClosed(1, AsyncQueue.SIZE + 5).mapToObj(Numbered::new).forEach(queue::add);
        goOn.complete(null);

        for (int number = 0; number <= AsyncQueue.SIZE; number++) {
            assertThat(heard.take()).isEqualTo(new Numbered(number));
        }
        queue.add(new Numbered(-1));
        assertThat(heard.take()).isEqualTo(new Numbered(-1));
    }

    private record Numbered(int number) implements RookEvent {}
}
