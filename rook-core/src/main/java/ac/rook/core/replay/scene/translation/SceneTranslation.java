/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.translation;

import ac.rook.core.replay.scene.Scene;
import ac.rook.core.replay.scene.view.SceneOutput;

import java.io.IOException;

public interface SceneTranslation {

    SceneTranslation NONE = new SceneTranslation() {
        @Override
        public Scene translate(Scene scene) {
            return scene;
        }

        @Override
        public SceneOutput wrap(SceneOutput output) {
            return output;
        }
    };

    Scene translate(Scene scene) throws IOException;

    SceneOutput wrap(SceneOutput output);
}
