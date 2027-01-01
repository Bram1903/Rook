/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.status;

import ac.rook.core.replay.recording.RecordingInfo;
import ac.rook.core.replay.scene.status.effect.RecordedEffects;
import ac.rook.core.replay.world.player.inventory.RecordedInventory;
import ac.rook.core.replay.world.session.client.RecordedClient;

import java.util.Optional;

// the recorded player at one moment. Empty is what the server did not send yet
public record PlayerStatus(
        RecordingInfo recording,
        RecordedInventory inventory,
        Optional<Vitals> vitals,
        RecordedEffects effects,
        RecordedClient client,
        Optional<Integer> pingMillis) {}
