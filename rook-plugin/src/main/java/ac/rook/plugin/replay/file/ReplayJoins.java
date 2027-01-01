/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.file;

import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.core.replay.scene.join.SceneJoin;
import ac.rook.core.replay.scene.join.SceneViewer;
import ac.rook.core.replay.scene.translation.TranslatedJoin;
import ac.rook.plugin.replay.viaversion.ViaVersionTranslators;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.user.ProtocolUser;

import java.util.Optional;

public final class ReplayJoins {

    private final RookProtocol rookProtocol;
    private final ViaVersionTranslators translators;

    public ReplayJoins(RookProtocol rookProtocol, ViaVersionTranslators translators) {
        this.rookProtocol = rookProtocol;
        this.translators = translators;
    }

    // empty where a client of the viewer's release cannot watch it
    public Optional<SceneJoin> of(RecordingSource source, ProtocolUser viewer) {
        Protocol recorded = source.info().release().protocol();
        if (recorded.equals(viewer.protocol())) {
            return Optional.of(SceneViewer::of);
        }
        return translators
                .between(recorded, viewer.protocol())
                .map(translator -> new TranslatedJoin(rookProtocol, source, translator));
    }
}
