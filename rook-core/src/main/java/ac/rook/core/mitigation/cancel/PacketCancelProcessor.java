/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.cancel;

import ac.rook.core.mitigation.MitigationActions;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.mitigation.recorded.cancel.CancelledPacket;
import ac.rook.core.mitigation.running.MitigationProcessor;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.teleport.Teleports;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketType;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public final class PacketCancelProcessor {

    private final RookPlayer player;

    @Getter
    private final InventoryResync inventoryResync;

    @Getter
    private final BlockResync blockResync;

    @Getter
    private final SprintResync sprintResync;

    private final CancelLimit cancelLimit;
    private final List<WaitingPacket> waiting = new ArrayList<>();
    private final Function<WaitingPacket, @Nullable CancelReason> mitigatedSince = this::mitigatedSince;
    private int waitingCount;
    private boolean moveCancelled; // of those waiting, what comes behind it was sent from where the server never has it

    public PacketCancelProcessor(RookPlayer player, MitigationActions actions) {
        this.player = player;
        this.inventoryResync = new InventoryResync(player, actions);
        this.blockResync = new BlockResync(player, inventoryResync);
        this.sprintResync = new SprintResync(player);
        this.cancelLimit = new CancelLimit(player);
    }

    public void startHold(long serial) {
        player.serverHold().waiting().startHold(serial);
    }

    public boolean cancelOrWait(MitigationType type, ServerboundPacket packet, ListenContext context) {
        return cancelOrWait(type, packet.type(), context.serial(), context.nanos());
    }

    public boolean cancelOrWait(MitigationType type, PacketType<?> packetType, long serial, long nanos) {
        MitigationProcessor mitigations = player.mitigations();
        CancelReason reason = findReason(type, nanos);
        if (reason != null) {
            cancel(type, packetType, reason, serial, nanos);
            return true;
        }
        if (mitigations.active(MitigationType.TICK, nanos)) {
            startHold(serial);
        }
        if (player.serverHold().waiting().startedThisTick()) {
            wait(type, packetType, serial, mitigations.packetNumber());
        }
        return false;
    }

    private @Nullable CancelReason findReason(MitigationType type, long nanos) {
        return switch (type) {
            case ATTACK, INTERACT -> hitReason(type, nanos);
            case MOVE -> moveReason(nanos);
            case BLOCK_PLACE, BLOCK_BREAK -> useReason(type, nanos);
            case ITEM_USE -> mitigated(type, nanos); // a release, without which the server keeps the item in use
            default -> null;
        };
    }

    private @Nullable CancelReason hitReason(MitigationType type, long nanos) {
        CancelReason reason = useReason(type, nanos);
        if (reason != null) {
            return reason;
        }
        return player.connectionLimits().staleView().cancels(type, nanos) ? CancelReason.of(Limit.LAG_SPIKE) : null;
    }

    private @Nullable CancelReason useReason(MitigationType type, long nanos) {
        CancelReason mitigated = mitigated(type, nanos);
        return mitigated == null ? positionReason(type, nanos) : mitigated;
    }

    // the server has the player where it should not be until a setback is accepted, or where a blink has carried it
    public @Nullable CancelReason positionReason(MitigationType type, long nanos) {
        if (player.mitigations().setbacks().running(nanos)) {
            return CancelReason.SETBACK;
        }
        return player.connectionLimits().blink().cancels(type, nanos) ? CancelReason.of(Limit.BLINK) : null;
    }

    private @Nullable CancelReason mitigated(MitigationType type, long nanos) {
        MitigationProcessor mitigations = player.mitigations();
        CancelReason active = mitigations.reason(type, nanos);
        return active != null ? active : mitigations.mitigatedSince(type, mitigations.packetNumber());
    }

    private @Nullable CancelReason moveReason(long nanos) {
        CancelReason byCheck = player.mitigations().consume(MitigationType.MOVE);
        return byCheck == null && beforeSetback(nanos) ? CancelReason.SETBACK : byCheck;
    }

    // from the setback until the server sent its teleports. Behind each one the server drops moves until the accept
    private boolean beforeSetback(long nanos) {
        Teleports teleports = player.teleports();
        return !teleports.pending()
                && player.simulation().setback().current().hasTeleportsLeft(teleports.sent(), nanos);
    }

    private void cancel(MitigationType type, PacketType<?> packetType, CancelReason reason, long serial, long nanos) {
        if (type == MitigationType.MOVE) {
            player.simulation().setback().moveCancelled();
        }
        if (Play.Serverbound.MOVE_VEHICLE.equals(packetType)) {
            player.trackers().vehicleMove().moveCancelled();
        }
        if (type == MitigationType.ITEM_USE && Play.Serverbound.PLAYER_ACTION.equals(packetType)) {
            player.mitigations().releaseCancelled();
        }
        player.serverHold().waiting().cancel(serial);
        CancelledPacket cancelled = new CancelledPacket(packetType.identifier().toString(), serial, reason);
        player.recording().event(CancelledPacket.TYPE, cancelled, nanos);
        blockResync.cancelled(serial, reason);
        if (type == MitigationType.INTERACT) { // Mob.mobInteract has filled or used the item on the client by then
            inventoryResync.request();
        }
        cancelLimit.cancelled(nanos);
    }

    private void wait(MitigationType type, PacketType<?> packetType, long serial, long packetNumber) {
        if (waitingCount == waiting.size()) {
            waiting.add(new WaitingPacket());
        }
        waiting.get(waitingCount++).set(type, packetType, serial, packetNumber);
    }

    // ViaBackwards makes it the accept a 26.3 server waits for, and Paper never sends a teleport again. Without it the
    // player stands still for everyone else, so only a wrong one is cancelled, and never without a new teleport
    public void acceptPosition(ServerboundPacket packet, ListenContext context) {
        MitigationProcessor mitigations = player.mitigations();
        CancelReason wrong = mitigations.consume(MitigationType.MOVE);
        if (wrong != null) {
            cancel(MitigationType.MOVE, packet, wrong, context);
            player.trackers().position().acceptCancelled();
            mitigations.setbacks().repeatTeleport(context.nanos());
        }
    }

    public void clearGround(ListenContext context) {
        if (player.mitigations().consume(MitigationType.GROUND) != null) {
            player.serverHold().waiting().clearGround(context.serial());
        }
    }

    public boolean cancelIfMitigated(MitigationType type, ServerboundPacket packet, ListenContext context) {
        CancelReason reason = mitigated(type, context.nanos());
        if (reason != null) {
            cancel(type, packet, reason, context);
        }
        return reason != null;
    }

    // LocalPlayer.drop has taken the item from its stack
    public void cancelDrop(PlayerAction packet, ListenContext context) {
        if (cancelIfMitigated(MitigationType.INVENTORY_CLICK, packet, context)) {
            inventoryResync.request();
        }
    }

    public void cancel(MitigationType type, ServerboundPacket packet, CancelReason reason, ListenContext context) {
        cancel(type, packet.type(), reason, context.serial(), context.nanos());
    }

    public boolean isWaiting(MitigationType type) {
        for (int index = 0; index < waitingCount; index++) {
            if (waiting.get(index).type() == type) {
                return true;
            }
        }
        return false;
    }

    public void cancelWaiting(MitigationType type, CancelReason reason, long nanos) {
        cancelWhere(packet -> packet.type() == type ? reason : null, nanos);
    }

    private void cancelWhere(Function<WaitingPacket, @Nullable CancelReason> cancelled, long nanos) {
        int remaining = 0;
        moveCancelled = false;
        for (int index = 0; index < waitingCount; index++) {
            WaitingPacket packet = waiting.get(index);
            CancelReason reason = cancelled.apply(packet);
            if (reason != null) {
                moveCancelled |= packet.type() == MitigationType.MOVE;
                cancel(packet.type(), Objects.requireNonNull(packet.packetType()), reason, packet.serial(), nanos);
            } else {
                Collections.swap(waiting, index, remaining++);
            }
        }
        waitingCount = remaining;
    }

    public void cancelMitigated(long nanos) {
        cancelWhere(mitigatedSince, nanos);
    }

    private @Nullable CancelReason mitigatedSince(WaitingPacket packet) {
        MitigationProcessor mitigations = player.mitigations();
        CancelReason mitigated = mitigations.mitigatedSince(packet.type(), packet.packetNumber());
        if (mitigated == null && moveCancelled && fromPosition(packet.type())) {
            return CancelReason.SETBACK;
        }
        return mitigated != null ? mitigated : mitigations.mitigatedSince(MitigationType.TICK, packet.packetNumber());
    }

    private static boolean fromPosition(MitigationType type) {
        return switch (type) {
            case ATTACK, INTERACT, BLOCK_PLACE, BLOCK_BREAK -> true;
            default -> false;
        };
    }

    public void serverTickStart(long nanos) {
        inventoryResync.serverTickStart(nanos);
    }

    public void tickEnd(long serial, long nanos) {
        cancelMitigated(nanos);
        player.mitigations().setbacks().tickEnd(nanos);
        player.simulation().setback().holdClosed(player.vehicle().newest());
        waitingCount = 0;
        blockResync.tickEnd();
        inventoryResync.tickEnd();
        sprintResync.tickEnd(nanos);
        player.serverHold().waiting().tickEnd(serial);
    }

    public void leavePlay(long serial, long nanos) {
        tickEnd(serial, nanos);
    }
}
