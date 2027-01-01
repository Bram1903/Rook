/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config.reload;

import ac.rook.plugin.config.yaml.Setting;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record SettingChange(String key, Setting before, Setting after) {

    private static final Setting NOT_SET = new Setting("not set", false);

    public boolean secret() {
        return before.secret() || after.secret();
    }

    static List<SettingChange> between(Map<String, Setting> before, Map<String, Setting> after) {
        Set<String> keys = new LinkedHashSet<>(after.keySet());
        keys.addAll(before.keySet());
        List<SettingChange> changes = new ArrayList<>();
        for (String key : keys) {
            SettingChange change =
                    new SettingChange(key, before.getOrDefault(key, NOT_SET), after.getOrDefault(key, NOT_SET));
            if (!change.before().equals(change.after())) {
                changes.add(change);
            }
        }
        return changes;
    }
}
