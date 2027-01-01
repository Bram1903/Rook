/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.mitigation.MitigationActions;
import ac.rook.core.mitigation.MitigationListener;
import ac.rook.core.player.connection.transaction.id.PingIdSource;
import ac.rook.protocol.RookProtocol;

public record PlayerServices(
        RookProtocol rookProtocol,
        CheckRegistry registry,
        ConfigHolder config,
        ViolationListener violationListener,
        MitigationListener mitigationListener,
        MitigationActions mitigationActions,
        PingIdSource pingIds) {}
