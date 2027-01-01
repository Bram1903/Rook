/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer;

import ac.rook.core.exemption.Exemption;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.core.replay.viewer.control.Control;
import ac.rook.protocol.chat.Text;

import java.util.Map;

public record ReplayRequest(
        ShownReplay replay, Exemption exemption, Map<Control, Text> controlNames, ViewerServer server) {}
