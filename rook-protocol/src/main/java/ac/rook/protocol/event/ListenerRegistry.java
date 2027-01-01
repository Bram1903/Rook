/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event;

import ac.rook.protocol.connection.ConnectionUser;
import ac.rook.protocol.event.packet.AttachmentStageListener;
import ac.rook.protocol.event.packet.Stage;
import ac.rook.protocol.event.packet.StageListener;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.event.packet.context.PacketContext;
import ac.rook.protocol.event.recording.RecorderFactory;
import ac.rook.protocol.event.user.AttachmentUserListener;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.event.user.UserEventContext;
import ac.rook.protocol.event.user.UserListener;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.user.attachment.Attachment;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class ListenerRegistry {
    private static final int MAX_FAILURE_LINES = 1;

    private final Listeners listeners;
    private final Position position;
    private final int priority;
    private final @Nullable StageListener<Packet, ListenContext> onFailure;
    private final @Nullable List<RegisteredListener<?>> group;

    public ListenerRegistry(Listeners listeners, Position position) {
        this(listeners, position, Priority.NORMAL, null, null);
    }

    private ListenerRegistry(
            Listeners listeners,
            Position position,
            int priority,
            @Nullable StageListener<Packet, ListenContext> onFailure,
            @Nullable List<RegisteredListener<?>> group) {
        this.listeners = listeners;
        this.position = position;
        this.priority = priority;
        this.onFailure = onFailure;
        this.group = group;
    }

    public ListenerRegistry priority(int priority) {
        return new ListenerRegistry(listeners, position, priority, onFailure, group);
    }

    // runs where a listener of a packet throws, while the packet can still be cancelled
    public ListenerRegistry onFailure(StageListener<Packet, ListenContext> onFailure) {
        return new ListenerRegistry(listeners, position, priority, onFailure, group);
    }

    public <P extends Packet> Registration listen(
            PacketTypes<P> types, StageListener<? super P, ? super ListenContext> listener) {
        return add(Stage.LISTEN, types, onFailure == null ? listener : guarded(listener, onFailure));
    }

    public <P extends Packet, T> Registration listen(
            Attachment<T> attachment,
            PacketTypes<P> types,
            AttachmentStageListener<? super P, ? super T, ? super ListenContext> listener) {
        return listen(types, attached(attachment, listener));
    }

    public <P extends Packet> Registration after(
            PacketTypes<P> types, StageListener<? super P, ? super AfterContext> listener) {
        return add(Stage.AFTER, types, listener);
    }

    public <P extends Packet, T> Registration after(
            Attachment<T> attachment,
            PacketTypes<P> types,
            AttachmentStageListener<? super P, ? super T, ? super AfterContext> listener) {
        return after(types, attached(attachment, listener));
    }

    public <C extends UserEventContext> Registration listen(UserEvent<C> event, UserListener<? super C> listener) {
        return add(List.of(registered(new ListenerTarget.Event(event), listener)));
    }

    public <T, C extends UserEventContext> Registration listen(
            Attachment<T> attachment, UserEvent<C> event, AttachmentUserListener<? super T, ? super C> listener) {
        return listen(event, (user, context) -> {
            T attached = ((ConnectionUser) user).attachments().get(attachment);
            if (attached != null) {
                listener.handle(attached, context);
            }
        });
    }

    public Registration record(RecorderFactory recorders) {
        return add(List.of(registered(new ListenerTarget.Recorders(position), recorders)));
    }

    // the listeners of a group start together, so no packet is seen by some of them alone
    public Registration register(ProtocolListeners added) {
        List<RegisteredListener<?>> collected = new ArrayList<>();
        added.register(new ListenerRegistry(listeners, position, priority, onFailure, collected));
        return add(collected);
    }

    private static <P extends Packet> StageListener<P, ListenContext> guarded(
            StageListener<? super P, ? super ListenContext> listener, StageListener<Packet, ListenContext> onFailure) {
        return (packet, context) -> {
            try {
                listener.handle(packet, context);
            } catch (Exception thrown) {
                onFailure.handle(packet, context);
                throw thrown;
            }
        };
    }

    private static <P extends Packet, T, C extends PacketContext> StageListener<P, C> attached(
            Attachment<T> attachment, AttachmentStageListener<? super P, ? super T, ? super C> listener) {
        return (packet, context) -> {
            T attached = ((ConnectionUser) context.user()).attachments().get(attachment);
            if (attached != null) {
                listener.handle(packet, attached, context);
            }
        };
    }

    private Registration add(Stage stage, PacketTypes<?> types, StageListener<?, ?> listener) {
        List<RegisteredListener<?>> added = new ArrayList<>(types.types().size());
        for (PacketType<?> type : types.types()) {
            added.add(registered(new ListenerTarget.PacketStage(position, stage, type), listener));
        }
        return add(added);
    }

    private Registration add(List<RegisteredListener<?>> added) {
        if (group != null) {
            group.addAll(added);
        } else {
            listeners.add(added);
        }
        return () -> listeners.remove(added);
    }

    private <L> RegisteredListener<L> registered(ListenerTarget target, L listener) {
        return new RegisteredListener<>(target, priority, listener, listeners.failures(MAX_FAILURE_LINES));
    }
}
