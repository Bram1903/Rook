/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.post.combined;

import java.util.Map;

record PostLine(String key, int count, Map<String, String> values) {

    PostLine after(PostLine before) {
        return new PostLine(key, before.count + count, values);
    }
}
