/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.order;

import ac.rook.core.player.client.tick.order.stage.StageSpan;
import ac.rook.core.player.client.tick.order.stage.TickStage;
import ac.rook.core.player.client.tick.order.stage.TickStages;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.packet.type.PacketType;
import lombok.Getter;

public final class TickOrder {

    @Getter
    private final EmptySwings emptySwings = new EmptySwings();

    private final Positions positions;
    private TickStage reached = TickStage.BETWEEN_TICKS;
    private PacketType<?> reachedBy = Play.Serverbound.CLIENT_TICK_END;
    private boolean attackedFirst;

    @Getter
    private boolean placedThisTick;

    private boolean pongFound;

    private boolean continuedBreak;
    private OrderViolation lastViolation = OrderViolation.NONE;

    public TickOrder(Positions positions) {
        this.positions = positions;
    }

    public void onPacket(ServerboundPacket packet, boolean screenOpen) {
        lastViolation = OrderViolation.NONE;
        if (Play.Serverbound.CLIENT_TICK_END.equals(packet.type())) {
            reach(TickStage.BETWEEN_TICKS, packet);
            placedThisTick = false;
            pongFound = false;
            continuedBreak = false;
            emptySwings.tickEnd();
            return;
        }
        emptySwings.onPacket(packet, screenOpen);
        placedThisTick |= packet instanceof UseItemOn;
        StageSpan span = TickStages.of(packet, positions);
        if (span == null) {
            return;
        }
        if (span.latest().before(reached)) {
            OrderViolation found = orderViolation(packet, span);
            lastViolation = found == OrderViolation.PONG_TICK && pongFound ? OrderViolation.NONE : found;
            pongFound |= found == OrderViolation.PONG_TICK;
        }
        continuedBreak |= ActionType.of(packet) == ActionType.CONTINUE_BREAK;
        if (reached.before(span.earliest())) {
            reach(span.earliest(), packet);
        }
    }

    private void reach(TickStage stage, ServerboundPacket by) {
        if (stage == TickStage.ACTIONS) {
            attackedFirst = ActionType.of(by).attacks();
        }
        reached = stage;
        reachedBy = by.type();
    }

    private OrderViolation orderViolation(ServerboundPacket packet, StageSpan span) {
        if (span.latest() == TickStage.BETWEEN_TICKS) {
            return PostPackets.inTick(packet);
        }
        if (!reached.before(TickStage.PLAYER_TICK)) {
            return PostPackets.post(packet);
        }
        if (reached != TickStage.ACTIONS) {
            return OrderViolation.NONE;
        }
        if (packet instanceof SetCarriedItem) {
            if (continuedBreak) {
                return OrderViolation.SLOT_BREAK;
            }
            return attackedFirst ? OrderViolation.SLOT_ATTACK : OrderViolation.SLOT_USE;
        }
        return span.latest() == TickStage.KEYBINDS ? OrderViolation.INVENTORY_ORDER : OrderViolation.NONE;
    }

    public boolean broke(OrderViolation orderViolation) {
        return lastViolation == orderViolation;
    }

    public String describe(ServerboundPacket packet) {
        return name(packet.type()) + " after " + name(reachedBy);
    }

    private static String name(PacketType<?> type) {
        return type.identifier().path();
    }
}
