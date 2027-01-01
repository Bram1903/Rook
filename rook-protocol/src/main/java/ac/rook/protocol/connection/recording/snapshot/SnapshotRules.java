/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.recording.snapshot;

import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.handshake.Handshake;
import ac.rook.protocol.packet.login.Login;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;

import java.util.HashMap;
import java.util.Map;

public final class SnapshotRules {

    public Map<PacketType<?>, SnapshotRule> all() {
        Map<PacketType<?>, SnapshotRule> rules = new HashMap<>();
        rules.put(Handshake.Serverbound.INTENTION, SnapshotRule.REPLACE);
        rules.put(Play.Clientbound.LOGIN, SnapshotRule.JOIN);
        rules.put(Play.Clientbound.RESPAWN, SnapshotRule.REPLACE);
        rules.put(Play.Clientbound.UPDATE_TAGS, SnapshotRule.REPLACE);
        rules.put(Login.Clientbound.LOGIN_FINISHED, SnapshotRule.REPLACE);
        rules.put(Login.Serverbound.LOGIN_ACKNOWLEDGED, SnapshotRule.REPLACE);
        rules.put(Configuration.Clientbound.SELECT_KNOWN_PACKS, SnapshotRule.ADD);
        rules.put(Configuration.Serverbound.SELECT_KNOWN_PACKS, SnapshotRule.REPLACE);
        rules.put(Configuration.Clientbound.REGISTRY_DATA, SnapshotRule.ADD);
        rules.put(Configuration.Clientbound.UPDATE_ENABLED_FEATURES, SnapshotRule.ADD);
        rules.put(Configuration.Clientbound.UPDATE_TAGS, SnapshotRule.ADD);
        rules.put(Configuration.Clientbound.FINISH_CONFIGURATION, SnapshotRule.ADD);
        rules.put(Configuration.Serverbound.FINISH_CONFIGURATION, SnapshotRule.REPLACE);
        rules.put(Play.Clientbound.START_CONFIGURATION, SnapshotRule.ADD);
        rules.put(Play.Serverbound.CONFIGURATION_ACKNOWLEDGED, SnapshotRule.RECONFIGURE);
        return rules;
    }
}
