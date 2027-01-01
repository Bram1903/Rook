/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.combat;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.attack.hit.EntityHit;
import ac.rook.core.player.action.attack.hit.EntityHits;
import ac.rook.core.player.action.attack.hit.HitKind;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketTypes;

import java.util.Locale;

public final class HitReach implements PacketCheck<ServerboundPacket>, TickEndCheck {

    public static final CheckInfo ATTACK = CheckInfo.of(
                    CheckCategory.COMBAT, "Attack", "Reach", "Hit an entity out of reach")
            .alertAt(1, 5)
            .banAt(50);
    public static final CheckInfo INTERACT = CheckInfo.of(
                    CheckCategory.COMBAT, "Interact", "Reach", "Interacted with an entity out of reach")
            .alertAt(3, 10)
            .banAt(20);

    private final HitKind kind;

    public HitReach(HitKind kind) {
        this.kind = kind;
    }

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.ATTACK, Play.Serverbound.INTERACT);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (!kind.sentBy(packet)) {
            return;
        }
        EntityHit newest = kind.of(player).newest();
        if (newest != null && (newest.outOfReach() || newest.tooClose())) {
            flagged(player, newest);
        }
    }

    private void flagged(RookPlayer player, EntityHit hit) {
        flagAndMitigate(player, kind.ladder(), details(hit));
    }

    @Override
    public void tickEnd(RookPlayer player) {
        EntityHits hits = kind.of(player);
        for (int index = 0; index < hits.count(); index++) {
            EntityHit hit = hits.get(index);
            boolean decided = hit.outOfReach();
            if (!decided && hit.withinReach().isFalse() && !player.mitigations().active(kind.mitigation())) {
                flagged(player, hit);
            }
        }
    }

    private static String details(EntityHit hit) {
        double range = hit.maxDistance();
        if (hit.tooClose()) {
            return String.format(
                    Locale.ROOT,
                    "closer than the minimum reach of %.3f",
                    hit.reach().min());
        }
        if (hit.outOfReach()) {
            return String.format(Locale.ROOT, "at least %.3f blocks away, reach %.3f", hit.minDistance(), range);
        }
        return String.format(Locale.ROOT, "%.3f blocks away, reach %.3f", hit.distance(), range);
    }
}
