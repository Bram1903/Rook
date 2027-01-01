/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.hud;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.packet.LastPackets;
import ac.rook.core.replay.world.packet.PacketKey;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.ResetScore;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetDisplayObjective;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetObjective;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetScore;
import ac.rook.protocol.world.scores.DisplaySlot;

final class ObjectiveTracker {

    private final RecordedHud hud;

    ObjectiveTracker(RecordedHud hud) {
        this.hud = hud;
    }

    void listen(PacketListeners listeners) {
        listeners.listen(Play.Clientbound.SET_OBJECTIVE, this::setObjective);
        listeners.listen(Play.Clientbound.SET_DISPLAY_OBJECTIVE, this::setDisplayObjective);
        listeners.listen(Play.Clientbound.SET_SCORE, this::setScore);
        listeners.listen(Play.Clientbound.RESET_SCORE, this::resetScore);
    }

    private void setObjective(SetObjective packet, PacketPlace place) {
        String name = packet.objectiveName();
        if (packet.action().equals(SetObjective.Action.REMOVE)) {
            hud.objectives().remove(name);
            if (hud.sidebar().equals(name)) {
                hud.sidebar("");
            }
            return;
        }
        if (packet.action().equals(SetObjective.Action.ADD)) {
            hud.objectives().putIfAbsent(name, new LastPackets());
        }
        hud.objectives().change(name, PacketKey.whole(packet.type()), place);
    }

    private void setDisplayObjective(SetDisplayObjective packet, PacketPlace place) {
        if (packet.slot().equals(DisplaySlot.SIDEBAR)) {
            hud.sidebar(hud.objectives().contains(packet.objectiveName()) ? packet.objectiveName() : "");
        }
    }

    private void setScore(SetScore packet, PacketPlace place) {
        hud.objectives().change(packet.objectiveName(), score(packet.owner()), place);
    }

    private void resetScore(ResetScore packet, PacketPlace place) {
        String objective = packet.objectiveName();
        if (objective == null) {
            hud.objectives().removeOfAll(score(packet.owner()));
        } else {
            hud.objectives().get(objective).ifPresent(scores -> scores.remove(score(packet.owner())));
        }
    }

    private static PacketKey score(String owner) {
        return new PacketKey(Play.Clientbound.SET_SCORE, owner);
    }
}
