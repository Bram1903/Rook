/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.player.mode;

import java.util.List;

// GameType.byId gives survival for an id it does not know
public final class GameModeIds {
    public static final List<GameMode> BY_ID =
            List.of(GameMode.SURVIVAL, GameMode.CREATIVE, GameMode.ADVENTURE, GameMode.SPECTATOR);

    private GameModeIds() {}

    public static GameMode byId(int id) {
        return id >= 0 && id < BY_ID.size() ? BY_ID.get(id) : GameMode.SURVIVAL;
    }

    public static int id(GameMode mode) {
        return BY_ID.indexOf(mode);
    }
}
