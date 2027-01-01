/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection;

import ac.rook.protocol.connection.packet.PacketStack;
import ac.rook.protocol.connection.recording.ConnectionRecording;
import ac.rook.protocol.event.Listeners;
import ac.rook.protocol.event.RegisteredListener;
import ac.rook.protocol.event.user.EventContext;
import ac.rook.protocol.event.user.PipelineChangeContext;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.event.user.UserEventContext;
import ac.rook.protocol.event.user.UserListener;
import ac.rook.protocol.user.pipeline.Pipeline;
import org.jspecify.annotations.Nullable;

import java.util.logging.Level;

public final class ConnectionEvents {
    private final ConnectionUser user;
    private final Listeners listeners;
    private final ConnectionRecording recording;
    private final PacketStack stack;
    private @Nullable Pipeline lastPipeline;

    public ConnectionEvents(
            ConnectionUser user, Listeners listeners, ConnectionRecording recording, PacketStack stack) {
        this.user = user;
        this.listeners = listeners;
        this.recording = recording;
        this.stack = stack;
    }

    public boolean listened(UserEvent<?> event) {
        return listeners(event).length > 0;
    }

    // makes what is attached at the event, ahead of the event itself
    public void prepare(UserEvent<UserEventContext> event) {
        inThread(() -> user.attachments().onEvent(event));
    }

    public void dispatch(UserEvent<UserEventContext> event) {
        EventContext context = new EventContext(user, event, stack.nanos());
        inThread(() -> {
            user.attachments().onEvent(event);
            recording.event(event, context.nanos());
            call(event, context);
        });
    }

    public void ended() {
        EventContext context = new EventContext(user, UserEvent.DISCONNECT, stack.nanos());
        inThread(() -> {
            user.attachments().onEvent(UserEvent.DISCONNECT);
            call(UserEvent.DISCONNECT, context);
        });
    }

    public void pipelineChanged(Pipeline now) {
        Pipeline before = lastPipeline;
        lastPipeline = now;
        if (before != null && !now.sameHandlers(before)) {
            inThread(() -> {
                user.attachments().onEvent(UserEvent.PIPELINE_CHANGED);
                call(UserEvent.PIPELINE_CHANGED, new PipelineChangeContext(user, stack.nanos(), now));
            });
        }
    }

    private void inThread(Runnable work) {
        Thread outer = user.thread().enter();
        try {
            work.run();
        } finally {
            user.thread().exit(outer);
        }
    }

    private void call(UserEvent<?> event, UserEventContext context) {
        for (RegisteredListener<UserListener<UserEventContext>> listener : listeners(event)) {
            try {
                listener.listener().handle(user, context);
            } catch (RuntimeException thrown) {
                listener.failures().log(Level.WARNING, thrown, () -> "Failed to handle " + event + " of " + user);
            }
        }
    }

    private RegisteredListener<UserListener<UserEventContext>>[] listeners(UserEvent<?> event) {
        return listeners.tables().event(event);
    }
}
