/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.lunar;

// turns on that the client lists its mods and reports its inventory
final class LunarSettings {
    static final String REPORTS = "packet_enrichment";

    private static final String TYPE = "lunarclient.apollo.configurable.v1.OverrideConfigurableSettingsMessage";
    private static final int SETTINGS = 1;
    private static final int MODULE = 2;
    private static final int ENABLE = 3;
    private static final int PROPERTY = 4;

    private static final int KEY = 1;
    private static final int VALUE = 2;
    private static final int BOOL_VALUE = 4;

    private LunarSettings() {}

    static byte[] message() {
        ProtobufWriter reports = module(REPORTS)
                .message(PROPERTY, on("player-inventory-open.send-packet"))
                .message(PROPERTY, on("player-inventory-close.send-packet"));
        ProtobufWriter settings =
                new ProtobufWriter().message(SETTINGS, module("mod_setting")).message(SETTINGS, reports);
        return ApolloMessage.write(TYPE, settings);
    }

    private static ProtobufWriter module(String name) {
        return new ProtobufWriter().text(MODULE, name).bool(ENABLE, true);
    }

    private static ProtobufWriter on(String property) {
        return new ProtobufWriter().text(KEY, property).message(VALUE, new ProtobufWriter().bool(BOOL_VALUE, true));
    }
}
