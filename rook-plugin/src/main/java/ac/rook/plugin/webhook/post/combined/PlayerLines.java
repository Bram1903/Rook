/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.post.combined;

import ac.rook.api.user.RookUser;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

record PlayerLines(RookUser user, Map<String, PostLine> byKey) {

    static PlayerLines of(RookUser user, PostLine line) {
        return new PlayerLines(user, Map.of(line.key(), line));
    }

    PlayerLines after(PlayerLines before) {
        Map<String, PostLine> combined = new LinkedHashMap<>(before.byKey);
        byKey.forEach((key, line) -> combined.merge(key, line, (earlier, latest) -> latest.after(earlier)));
        return new PlayerLines(user, combined);
    }

    Collection<PostLine> lines() {
        return byKey.values();
    }

    int count() {
        return lines().stream().mapToInt(PostLine::count).sum();
    }
}
