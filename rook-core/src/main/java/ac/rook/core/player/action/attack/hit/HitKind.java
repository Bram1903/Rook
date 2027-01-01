/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.hit;

import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.serverbound.action.entity.Attack;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import lombok.Getter;

@Getter
public enum HitKind {
    ATTACK(MitigationType.ATTACK, MitigationLadder.HIT),
    INTERACT(MitigationType.INTERACT, MitigationLadder.INTERACT);

    private final MitigationType mitigation;
    private final MitigationLadder ladder;

    HitKind(MitigationType mitigation, MitigationLadder ladder) {
        this.mitigation = mitigation;
        this.ladder = ladder;
    }

    public boolean sentBy(ServerboundPacket packet) {
        return switch (packet) {
            case Attack _ -> this == ATTACK;
            case Interact interact -> Interact.Action.ATTACK.equals(interact.action()) == (this == ATTACK);
            default -> false;
        };
    }

    public EntityHits of(RookPlayer player) {
        return this == ATTACK ? player.attacks() : player.interactions();
    }
}
