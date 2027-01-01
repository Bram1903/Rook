/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check;

import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckNames;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.PacketChecks;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.check.type.AimCheck;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.PongCheck;
import ac.rook.core.check.type.PositionCheck;
import ac.rook.core.check.type.RotationCheck;
import ac.rook.core.check.type.TypedChecks;
import ac.rook.core.check.type.tick.SimulatedTickCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.check.violation.Violations;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.AimProcessor;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.common.serverbound.Pong;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class Checks {

    private static final int NONE = -1;

    private final RookPlayer player;
    private final ConfigHolder config;
    private final CheckNames names;
    private final Check[] all;
    private final PacketChecks packetChecks;
    private final TypedChecks<PongCheck> pongChecks;
    private final TypedChecks<PositionCheck> positionChecks;
    private final TypedChecks<RotationCheck> rotationChecks;
    private final TypedChecks<TickEndCheck> tickEndChecks;
    private final TypedChecks<SimulatedTickCheck> simulatedTickChecks;
    private final TypedChecks<AimCheck> aimChecks;

    @Getter
    private final AimProcessor aim;

    @Getter
    private long nanos;

    @Getter
    private int calling = NONE;

    public Checks(RookPlayer player, CheckRegistry registry, ConfigHolder config, ViolationListener listener) {
        this.player = player;
        this.config = config;
        this.names = registry.names();
        this.all = create(registry.checks());
        this.packetChecks = registry.packetChecks();
        this.pongChecks = new TypedChecks<>(all, PongCheck.class);
        this.positionChecks = new TypedChecks<>(all, PositionCheck.class);
        this.rotationChecks = new TypedChecks<>(all, RotationCheck.class);
        this.tickEndChecks = new TypedChecks<>(all, TickEndCheck.class);
        this.simulatedTickChecks = new TypedChecks<>(all, SimulatedTickCheck.class);
        this.aimChecks = new TypedChecks<>(all, AimCheck.class);
        this.aim = new AimProcessor(player, listener);
    }

    public void packet(ServerboundPacket packet, long nanos) {
        RookConfig current = startPacket(packet, nanos);
        try {
            for (int check : packetChecks.of(packet.type())) {
                if (begin(current, check)) {
                    packet((PacketCheck<?>) all[check], packet);
                }
            }
        } finally {
            calling = NONE;
        }
    }

    public void sent(ServerboundPacket packet) {
        player.tickOrder().onPacket(packet, player.inventory().menus().open().isTrue());
    }

    private RookConfig startPacket(ServerboundPacket packet, long nanos) {
        sent(packet);
        player.mitigations().newPacket();
        return start(nanos);
    }

    @SuppressWarnings("unchecked")
    private <P extends ServerboundPacket> void packet(PacketCheck<P> check, ServerboundPacket packet) {
        check.packet(player, (P) packet);
    }

    private RookConfig start(long nanos) {
        this.nanos = nanos;
        return config.current();
    }

    private boolean begin(RookConfig current, int check) {
        for (int index = names.first(check); index < names.end(check); index++) {
            if (current.check(index).enabled()) {
                calling = index;
                return true;
            }
        }
        return false;
    }

    public void pong(Pong packet, long nanos) {
        RookConfig current = startPacket(packet, nanos);
        try {
            for (int index = 0; index < pongChecks.size(); index++) {
                if (begin(current, pongChecks.index(index))) {
                    pongChecks.check(index).pong(player, packet);
                }
            }
        } finally {
            calling = NONE;
        }
    }

    public void position(double x, double y, double z, long nanos) {
        RookConfig current = start(nanos);
        try {
            for (int index = 0; index < positionChecks.size(); index++) {
                if (begin(current, positionChecks.index(index))) {
                    positionChecks.check(index).position(player, x, y, z);
                }
            }
        } finally {
            calling = NONE;
        }
    }

    public void rotation(Rotation rotation, long nanos) {
        RookConfig current = start(nanos);
        try {
            for (int index = 0; index < rotationChecks.size(); index++) {
                if (begin(current, rotationChecks.index(index))) {
                    rotationChecks.check(index).rotation(player, rotation);
                }
            }
        } finally {
            calling = NONE;
        }
    }

    public void tickEnd(long nanos) {
        RookConfig current = start(nanos);
        try {
            for (int index = 0; index < tickEndChecks.size(); index++) {
                if (begin(current, tickEndChecks.index(index))) {
                    tickEndChecks.check(index).tickEnd(player);
                }
            }
            if (aim.tickEnd()) {
                aim(current);
            }
        } finally {
            calling = NONE;
        }
    }

    private void aim(RookConfig current) {
        for (int index = 0; index < aimChecks.size(); index++) {
            if (begin(current, aimChecks.index(index))) {
                aimChecks.check(index).aim(player, aim);
            }
        }
    }

    public void tickSimulated(long nanos) {
        RookConfig current = start(nanos);
        try {
            for (int index = 0; index < simulatedTickChecks.size(); index++) {
                if (begin(current, simulatedTickChecks.index(index))) {
                    simulatedTickChecks.check(index).tickSimulated(player);
                }
            }
        } finally {
            calling = NONE;
        }
    }

    int flag(Check check, @Nullable CheckInfo type, String reason, String details) {
        calling = indexOf(check, type);
        if (!config.current().check(calling).enabled()) {
            return Violations.NOT_FLAGGED;
        }
        return player.violations().flag(calling, reason, details, nanos);
    }

    private int indexOf(Check check, @Nullable CheckInfo type) {
        for (int index = 0; index < all.length; index++) {
            if (all[index] == check) {
                return type == null ? names.first(index) : names.indexOf(index, type);
            }
        }
        throw new IllegalArgumentException("Not a check of this player: " + check);
    }

    private static Check[] create(List<RegisteredCheck> registered) {
        Check[] checks = new Check[registered.size()];
        for (int index = 0; index < checks.length; index++) {
            checks[index] = registered.get(index).factory().get();
        }
        return checks;
    }
}
