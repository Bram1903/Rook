/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.runtime;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LifecycleTest {

    @Test
    void whatStartedLastStopsFirstAndAFailureStopsNothingElse() {
        List<String> stopped = new ArrayList<>();
        Lifecycle lifecycle = new Lifecycle(null);
        lifecycle.started("protocol", stopped::add);
        lifecycle.started("menus", _ -> {
            throw new IllegalStateException("menus");
        });
        lifecycle.started("commands", stopped::add);

        lifecycle.stop();
        lifecycle.stop();

        assertThat(stopped).containsExactly("commands", "protocol");
    }
}
