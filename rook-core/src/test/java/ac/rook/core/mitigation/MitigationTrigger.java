/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.PacketGroups;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.simulation.setback.SetbackPosition;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.user.ProtocolUser;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// a check that mitigates when the test says, at the next packet of a type, and what rook-plugin was called for
public final class MitigationTrigger implements MitigationListener, MitigationActions {

    public static final CheckInfo INFO = CheckInfo.of(CheckCategory.PACKET, "Trigger", "Mitigates on request");

    private final List<String> calls = new ArrayList<>();
    private final List<MitigationType> started = new ArrayList<>();
    private @Nullable PacketType<?> type;
    private @Nullable Mitigation mitigation;
    private boolean cancelEvents;

    public CheckRegistry registry() {
        return new CheckRegistry(List.of(new RegisteredCheck(INFO, Trigger::new)));
    }

    public CheckRegistry registryBeside(CheckRegistry others) {
        List<RegisteredCheck> checks = new ArrayList<>(others.checks());
        checks.add(new RegisteredCheck(INFO, Trigger::new));
        return new CheckRegistry(checks);
    }

    public void atNext(PacketType<?> type, Mitigation mitigation) {
        this.type = type;
        this.mitigation = mitigation;
    }

    // another plugin that cancels every mitigation event
    public void cancelEvents() {
        cancelEvents = true;
    }

    public List<String> calls() {
        return calls;
    }

    @Override
    public Optional<String> cancelledBy(RookPlayer player, CheckInfo check, Mitigation mitigation) {
        calls.add("event " + mitigation);
        return cancelEvents ? Optional.of("Staff") : Optional.empty();
    }

    @Override
    public void mitigated(RookPlayer player, CheckInfo check, Mitigation mitigation) {
        calls.add("mitigated " + mitigation);
    }

    // the types the server was sent, to end what goes on of them
    public List<MitigationType> started() {
        return started;
    }

    @Override
    public void stop(ProtocolUser user, MitigationType type) {
        started.add(type);
    }

    @Override
    public void resyncInventory(ProtocolUser user) {
        calls.add("resync inventory");
    }

    @Override
    public void setback(RookPlayer player, List<SetbackPosition> positions) {
        SetbackPosition place = positions.getFirst();
        calls.add("setback " + place.position().x() + " " + place.position().y() + " "
                + place.position().z());
    }

    @Override
    public void setBackVehicle(RookPlayer player, int vehicle, @Nullable SetbackPosition place) {
        calls.add("setback vehicle");
    }

    private final class Trigger implements PacketCheck<ServerboundPacket> {

        @Override
        public PacketTypes<ServerboundPacket> packetTypes() {
            return PacketGroups.EVERY;
        }

        @Override
        public void packet(RookPlayer player, ServerboundPacket packet) {
            Mitigation next = mitigation;
            if (next != null && packet.type().equals(type)) {
                mitigation = null;
                player.mitigations().mitigate(next);
            }
        }
    }
}
