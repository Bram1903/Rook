/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.order.stage;

public record StageSpan(TickStage earliest, TickStage latest) {

    static final StageSpan BETWEEN_TICKS = only(TickStage.BETWEEN_TICKS);
    static final StageSpan BETWEEN_TICKS_OR_KEYBINDS = new StageSpan(TickStage.BETWEEN_TICKS, TickStage.KEYBINDS);
    static final StageSpan BETWEEN_TICKS_OR_PLAYER_TICK = new StageSpan(TickStage.BETWEEN_TICKS, TickStage.PLAYER_TICK);
    static final StageSpan BETWEEN_TICKS_OR_ACTIONS = new StageSpan(TickStage.BETWEEN_TICKS, TickStage.ACTIONS);
    static final StageSpan BETWEEN_TICKS_OR_MOVEMENT = new StageSpan(TickStage.BETWEEN_TICKS, TickStage.MOVEMENT);
    static final StageSpan SELECTED_SLOT = new StageSpan(TickStage.GAME_MODE_TICK, TickStage.KEYBINDS);
    static final StageSpan KEYBINDS = only(TickStage.KEYBINDS);
    static final StageSpan KEYBINDS_OR_ACTIONS = new StageSpan(TickStage.KEYBINDS, TickStage.ACTIONS);
    static final StageSpan ACTIONS = only(TickStage.ACTIONS);
    static final StageSpan PLAYER_TICK = only(TickStage.PLAYER_TICK);
    static final StageSpan SPRINTING = new StageSpan(TickStage.PLAYER_TICK, TickStage.VEHICLE_MOVEMENT);
    static final StageSpan MOVEMENT = only(TickStage.MOVEMENT);

    private static StageSpan only(TickStage stage) {
        return new StageSpan(stage, stage);
    }
}
