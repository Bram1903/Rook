/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.update;

import ac.rook.platform.build.PublishedBuild;
import org.bukkit.permissions.Permissible;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

// the newer build of Rook there is now, for who may see it
public final class AvailableUpdate {

    private static final String PERMISSION = "rook.alerts.update";

    private volatile @Nullable PublishedBuild build;

    void set(PublishedBuild build) {
        this.build = build;
    }

    void clear() {
        build = null;
    }

    public Optional<PublishedBuild> build() {
        return Optional.ofNullable(build);
    }

    public Optional<PublishedBuild> visibleTo(Permissible viewer) {
        return build().filter(_ -> viewer.hasPermission(PERMISSION));
    }
}
