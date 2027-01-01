/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.lunar;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// InstalledModsResponse, one page of the mods the player added to Lunar Client. Those it ships are left out, as no
// player can take them out
public record InstalledMods(String requestId, boolean last, List<String> ids) {
    static final String TYPE = "lunarclient.apollo.modsetting.v1.InstalledModsResponse";
    private static final int REQUEST_ID = 1;
    private static final int PAGE = 2;
    private static final int TOTAL_PAGES = 3;
    private static final int GROUP = 4;

    private static final int GROUP_TYPE = 1;
    private static final int GROUP_MOD = 2;
    private static final int FABRIC_INTERNAL = 1;
    private static final int FORGE_INTERNAL = 3;

    private static final int MOD_ID = 1;

    public InstalledMods {
        ids = List.copyOf(ids);
    }

    public static Optional<InstalledMods> read(byte[] payload) {
        try {
            ApolloMessage message = ApolloMessage.read(payload);
            return message.type().equals(TYPE) ? Optional.of(read(message.value())) : Optional.empty();
        } catch (IllegalArgumentException damaged) {
            return Optional.empty();
        }
    }

    static InstalledMods read(ProtobufReader response) {
        String requestId = "";
        long page = 0;
        long pages = 0;
        List<String> ids = new ArrayList<>();
        while (response.next()) {
            switch (response.field()) {
                case REQUEST_ID -> requestId = response.text();
                case PAGE -> page = response.number();
                case TOTAL_PAGES -> pages = response.number();
                case GROUP -> ids.addAll(added(response.message()));
                default -> {}
            }
        }
        return new InstalledMods(requestId, page >= pages - 1, ids);
    }

    private static List<String> added(ProtobufReader group) {
        long type = 0;
        List<String> ids = new ArrayList<>();
        while (group.next()) {
            if (group.field() == GROUP_TYPE) {
                type = group.number();
            } else if (group.field() == GROUP_MOD) {
                ids.add(id(group.message()));
            }
        }
        return type == FABRIC_INTERNAL || type == FORGE_INTERNAL ? List.of() : ids;
    }

    private static String id(ProtobufReader mod) {
        String id = "";
        while (mod.next()) {
            if (mod.field() == MOD_ID) {
                id = mod.text();
            }
        }
        return id;
    }
}
