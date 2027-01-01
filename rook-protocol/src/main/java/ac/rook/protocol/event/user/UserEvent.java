/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.user;

import java.util.List;

@SuppressWarnings("UnusedTypeParameter")
public final class UserEvent<C extends UserEventContext> {
    public static final UserEvent<UserEventContext> CONNECT = new UserEvent<>("connect", 0);
    public static final UserEvent<UserEventContext> HANDSHAKE = new UserEvent<>("handshake", 1);
    public static final UserEvent<UserEventContext> LOGIN = new UserEvent<>("login", 2);
    public static final UserEvent<UserEventContext> CONFIGURATION = new UserEvent<>("configuration", 3);
    public static final UserEvent<UserEventContext> JOIN = new UserEvent<>("join", 4);
    public static final UserEvent<UserEventContext> PLAYER_AVAILABLE = new UserEvent<>("player_available", 5);
    public static final UserEvent<PipelineChangeContext> PIPELINE_CHANGED = new UserEvent<>("pipeline_changed", 6);
    public static final UserEvent<UserEventContext> DISCONNECT = new UserEvent<>("disconnect", 7);

    public static final List<UserEvent<?>> ALL =
            List.of(CONNECT, HANDSHAKE, LOGIN, CONFIGURATION, JOIN, PLAYER_AVAILABLE, PIPELINE_CHANGED, DISCONNECT);

    private final String name;
    private final int index;

    private UserEvent(String name, int index) {
        this.name = name;
        this.index = index;
    }

    public String name() {
        return name;
    }

    public int index() {
        return index;
    }

    @Override
    public String toString() {
        return name;
    }
}
