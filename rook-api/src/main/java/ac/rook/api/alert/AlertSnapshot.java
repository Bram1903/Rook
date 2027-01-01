/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert;

import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

record AlertSnapshot(RookAlertFeed feed, UUID player, Map<String, String> values) implements RookAlertSnapshot {

    @Override
    public RookAlertSnapshot with(String name, String value) {
        Map<String, String> changed = new LinkedHashMap<>(values);
        changed.put(name, value);
        return RookAlertSnapshot.of(feed, player, changed);
    }

    @Override
    public RookAlertSnapshot without(String name) {
        Map<String, String> changed = new LinkedHashMap<>(values);
        changed.remove(name);
        return RookAlertSnapshot.of(feed, player, changed);
    }

    @Override
    public String toJson() {
        JsonObject texts = new JsonObject();
        values.forEach(texts::addProperty);
        JsonObject alert = new JsonObject();
        alert.addProperty("feed", feed.name());
        alert.addProperty("player", player.toString());
        alert.add("values", texts);
        return alert.toString();
    }
}
