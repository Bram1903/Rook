/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.player.login;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.world.dimension.Dimension;

import java.util.List;

public final class LoginFields {
    public static final IntField ENTITY_ID = new IntField(11);
    public static final BooleanField HARDCORE = new BooleanField(12);
    public static final ObjectField<List<Dimension>> LEVELS = new ObjectField<>(13);
    public static final IntField MAX_PLAYERS = new IntField(15);
    public static final IntField CHUNK_RADIUS = new IntField(16);
    public static final IntField SIMULATION_DISTANCE = new IntField(17);
    public static final BooleanField REDUCED_DEBUG_INFO = new BooleanField(18);
    public static final BooleanField SHOW_DEATH_SCREEN = new BooleanField(19);
    public static final BooleanField DO_LIMITED_CRAFTING = new BooleanField(20);
    public static final BooleanField ONLINE_MODE = new BooleanField(21);
    public static final BooleanField ENFORCES_SECURE_CHAT = new BooleanField(22);
}
