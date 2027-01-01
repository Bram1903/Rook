/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit;

import ac.rook.core.config.section.ConfigSection;
import lombok.With;

public record ConnectionConfig(
        @With boolean mitigate,
        boolean pauseOutbound,
        boolean disconnectOutOfOrder,
        boolean allowUnsupportedClients,
        int maxPingMillis,
        double maxExtraReach,
        int maxBlinkTicks,
        int pongTimeoutSeconds,
        int timeoutSeconds) {

    public static final ConnectionConfig DEFAULT = new ConnectionConfig(true, true, true, false, 500, 1.0, 10, 10, 30);

    private static final int MIN_PING_MILLIS = 50;

    public static ConnectionConfig read(ConfigSection connection, ConnectionConfig defaults) {
        return new ConnectionConfig(
                connection.bool("mitigate", defaults.mitigate()),
                connection.bool("pause-outbound", defaults.pauseOutbound()),
                connection.bool("disconnect-out-of-order", defaults.disconnectOutOfOrder()),
                connection.bool("allow-unsupported-clients", defaults.allowUnsupportedClients()),
                Math.max(MIN_PING_MILLIS, connection.number("max-ping-millis", defaults.maxPingMillis())),
                Math.max(0.0, connection.decimal("max-extra-reach", defaults.maxExtraReach())),
                connection.number("max-blink-ticks", defaults.maxBlinkTicks()),
                connection.number("pong-timeout-seconds", defaults.pongTimeoutSeconds()),
                connection.number("timeout-seconds", defaults.timeoutSeconds()));
    }
}
