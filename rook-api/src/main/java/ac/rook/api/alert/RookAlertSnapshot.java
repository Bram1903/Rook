/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.ApiStatus;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * The values of an alert, without the formatting of {@code messages.yml}. Use it to change an alert or send it to
 * another server, and show it with {@link RookAlerts#show(RookAlertSnapshot)}. Immutable.
 *
 * {@snippet :
 * String json = event.snapshot().without("client").with("server", "Arena 3").toJson();
 * rook.alerts().show(RookAlertSnapshot.fromJson(json));
 * }
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookAlertSnapshot {

    /**
     * Creates an alert.
     *
     * @param feed the feed to show it in
     * @param player the UUID of the player it is about
     * @param values its {@link #values()}
     * @return the alert
     * @since 1.0.0
     */
    static RookAlertSnapshot of(RookAlertFeed feed, UUID player, Map<String, String> values) {
        Map<String, String> copy = new LinkedHashMap<>();
        values.forEach((name, value) ->
                copy.put(Objects.requireNonNull(name, "name"), Objects.requireNonNull(value, "value")));
        return new AlertSnapshot(
                Objects.requireNonNull(feed, "feed"),
                Objects.requireNonNull(player, "player"),
                Collections.unmodifiableMap(copy));
    }

    /**
     * Parses the JSON of {@link #toJson()}.
     *
     * @param json the JSON
     * @return the alert
     * @throws IllegalArgumentException if the JSON is not an alert, or its feed does not exist in this version
     * @since 1.0.0
     */
    static RookAlertSnapshot fromJson(String json) {
        try {
            JsonObject alert = JsonParser.parseString(json).getAsJsonObject();
            Map<String, String> values = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> value :
                    alert.getAsJsonObject("values").entrySet()) {
                values.put(value.getKey(), value.getValue().getAsString());
            }
            return of(
                    RookAlertFeed.valueOf(alert.get("feed").getAsString()),
                    UUID.fromString(alert.get("player").getAsString()),
                    values);
        } catch (JsonParseException
                | IllegalStateException
                | NullPointerException
                | ClassCastException
                | UnsupportedOperationException cause) {
            throw new IllegalArgumentException("Not a valid alert", cause);
        }
    }

    /**
     * Returns the feed the alert is shown in.
     *
     * @return the feed
     * @since 1.0.0
     */
    RookAlertFeed feed();

    /**
     * Returns the player the alert is about.
     *
     * @return the player's UUID
     * @since 1.0.0
     */
    UUID player();

    /**
     * Returns the values of the placeholders in {@code messages.yml}, by their name without {@code rk_}, such as
     * {@code check} and {@code level}. There are two more: {@code family} is {@code true} if several types of a check
     * are shown as one, and {@code mitigates} is {@code true} if the check mitigates.
     *
     * @return an unmodifiable map
     * @since 1.0.0
     */
    Map<String, String> values();

    /**
     * Returns this alert with a value added or replaced. A new name can be used as a placeholder in
     * {@code messages.yml}.
     *
     * @param name the name in {@link #values()}
     * @param value the value as plain text
     * @return a new alert
     * @since 1.0.0
     */
    RookAlertSnapshot with(String name, String value);

    /**
     * Returns this alert without a value. Hover lines that use the value are left out.
     *
     * @param name the name in {@link #values()}
     * @return a new alert
     * @since 1.0.0
     */
    RookAlertSnapshot without(String name);

    /**
     * Returns the alert as a JSON object with {@code feed}, {@code player} and the object {@code values}. Programs
     * without Rook, such as a proxy or a bot, can use it too.
     *
     * @return the JSON
     * @since 1.0.0
     */
    String toJson();
}
