/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod;

import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.mod.ListedMod;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.mod.disable.ConsumableOptimizer;
import ac.rook.core.player.client.mod.disable.FastCrystal;
import ac.rook.core.player.client.mod.disable.WalksyLib;
import ac.rook.core.player.client.mod.lookup.ModLookup;
import ac.rook.core.player.client.mod.lunar.LunarChannel;
import ac.rook.core.player.client.mod.marlow.MarlowOptimizer;
import ac.rook.core.player.client.mod.payload.ModPayloads;
import ac.rook.core.player.client.mod.payload.ModProtocol;
import ac.rook.core.player.client.mod.payload.PayloadChannel;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.movement.input.HeldKeys;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.packet.common.clientbound.ClientboundCustomPayload;
import ac.rook.protocol.packet.common.serverbound.ServerboundCustomPayload;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import lombok.Getter;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ModTracker {

    private final RookPlayer player;
    private final ClientMods mods;
    private final ConfigHolder config;
    private final ViolationListener listener;

    @Getter
    private final ModLookup lookup;

    private final ModPayloads payloads;
    private final List<ModProtocol> protocols;
    private final List<PayloadChannel<?>> channels;
    private final PayloadChannel<List<String>> register;
    private final Set<String> reported = new HashSet<>();
    private List<ListedMod> found = List.of();
    private boolean playing;

    public ModTracker(RookPlayer player, RookProtocol rookProtocol, ConfigHolder config, ViolationListener listener) {
        this.player = player;
        this.mods = player.mods();
        this.config = config;
        this.listener = listener;
        this.lookup = new ModLookup(player, rookProtocol, mods::addKey);
        this.payloads = new ModPayloads(player, rookProtocol);
        this.protocols = List.of(
                new FastCrystal(),
                new WalksyLib(),
                new ConsumableOptimizer(),
                new MarlowOptimizer(player, listener),
                new LunarChannel(player.user().uniqueId(), player.inventoryReports(), mods::addModId));
        this.channels = List.<PayloadChannel<?>>copyOf(protocols.stream()
                .flatMap(protocol -> protocol.channels().stream())
                .toList());
        this.register = new PayloadChannel<>(PayloadType.REGISTER, names -> names.forEach(mods::addChannel));
    }

    public void login(AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        playing = true;
        lookup.send(config.current().mods().keys(), context.nanos());
        protocols.forEach(ModProtocol::login);
        restart(context.nanos());
    }

    public void respawn(AfterContext context) {
        if (!context.cancelled()) {
            restart(context.nanos());
        }
    }

    public void containerClick(ContainerClick packet, long nanos) {
        if (packet.containerId() == InventoryMenu.CONTAINER_ID
                && player.inventoryReports().firstMissing()) {
            restart(nanos);
        }
    }

    private void restart(long nanos) {
        protocols.forEach(ModProtocol::restart);
        update(nanos);
    }

    public void customPayload(ClientboundCustomPayload packet, AfterContext context) {
        if (context.cancelled() || context.origin() == Origin.ROOK) {
            return;
        }
        for (ModProtocol protocol : protocols) {
            protocol.serverPayload(packet.channel(), packet.data());
        }
        update(context.nanos());
    }

    private void update(long nanos) {
        if (!playing) {
            return;
        }
        payloads.at(nanos);
        for (ModProtocol protocol : protocols) {
            protocol.update(payloads);
        }
    }

    public void startConfiguration(AfterContext context) {
        playing &= context.cancelled();
    }

    public void customPayload(ServerboundCustomPayload packet, long nanos) {
        mods.addChannel(packet.channel());
        if (register.onPacket(packet) || read(packet)) {
            update(nanos);
        }
    }

    private boolean read(ServerboundCustomPayload packet) {
        for (PayloadChannel<?> channel : channels) {
            if (channel.onPacket(packet)) {
                return true;
            }
        }
        return false;
    }

    public void tickEnd(long nanos) {
        boolean walking = player.keys().movementKeyDown() && HeldKeys.certain(player);
        player.inventoryReports().tickEnd(walking, player.mayBeCreative());
        mods.update(config.current().mods());
        if (found != mods.found()) {
            found = mods.found();
            found.stream().filter(mod -> reported.add(mod.name())).forEach(mod -> report(mod, nanos));
        }
    }

    private void report(ListedMod mod, long nanos) {
        if (player.recording().cancelled(listener.cancelledBy(player, mod), "mod", mod.name(), "", nanos)) {
            mods.leaveAlone(mod);
        }
    }
}
