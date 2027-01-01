/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory;

import ac.rook.core.LabelledClient;
import ac.rook.core.PlaySession;
import ac.rook.core.check.ViolationLog;
import ac.rook.core.check.impl.inventory.click.ClickSlot;
import ac.rook.core.check.impl.inventory.click.ClickType;
import ac.rook.core.check.impl.inventory.item.ItemMissing;
import ac.rook.core.check.impl.inventory.open.hands.InventoryAttack;
import ac.rook.core.check.impl.inventory.open.hands.InventoryBreak;
import ac.rook.core.check.impl.inventory.open.hands.InventoryInteract;
import ac.rook.core.check.impl.inventory.open.hands.InventoryUse;
import ac.rook.core.check.impl.inventory.open.movement.InventoryGlide;
import ac.rook.core.check.impl.inventory.open.movement.InventoryJump;
import ac.rook.core.check.impl.inventory.open.movement.InventoryMove;
import ac.rook.core.check.impl.inventory.open.movement.InventoryRotate;
import ac.rook.core.check.impl.inventory.open.slot.InventoryDrop;
import ac.rook.core.check.impl.inventory.open.slot.InventoryPick;
import ac.rook.core.check.impl.inventory.open.slot.InventorySlot;
import ac.rook.core.check.impl.inventory.open.slot.InventorySwap;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.MitigationTrigger;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;

import java.util.List;
import java.util.function.Consumer;

public final class InventoryCheckSession {

    public static final int CHEST = 4;

    private static final List<CheckInfo> CHECKED = List.of(
            InventoryAttack.INFO,
            InventoryInteract.INFO,
            InventoryUse.INFO,
            InventoryBreak.INFO,
            InventoryDrop.INFO,
            InventorySwap.INFO,
            InventorySlot.INFO,
            InventoryMove.INFO,
            InventoryJump.INFO,
            InventoryPick.INFO,
            InventoryGlide.INFO,
            ClickSlot.INFO,
            ClickType.INFO,
            ItemMissing.INFO,
            InventoryRotate.INFO);
    private static final CheckRegistry INVENTORY_CHECKS = new CheckRegistry(CheckRegistry.standard().checks().stream()
            .filter(check -> CHECKED.containsAll(check.infos()))
            .toList());

    private final ViolationLog log = new ViolationLog();
    private final MitigationTrigger mitigations = new MitigationTrigger();
    private final PlaySession session;
    private final WorldSession world;
    private final LabelledClient client;

    public InventoryCheckSession(Release release) {
        this(release, INVENTORY_CHECKS);
    }

    public InventoryCheckSession(Release release, CheckRegistry registry) {
        session = new PlaySession(
                release,
                registry,
                new ConfigHolder(RookConfig.defaults(registry)),
                log,
                mitigations,
                mitigations,
                true);
        world = new WorldSession(session);
        client = new LabelledClient(session);
        receive(serverTick(() -> {}));
    }

    public PlaySession session() {
        return session;
    }

    public RookPlayer player() {
        return session.player();
    }

    public List<String> flags() {
        return log.lines().stream().filter(line -> line.startsWith("flag ")).toList();
    }

    public List<String> mitigationsRequested() {
        return mitigations.calls();
    }

    public boolean inventoryMitigated() {
        return player().mitigations()
                .active(MitigationType.INVENTORY_CLICK, player().checks().nanos());
    }

    public List<String> toServer() {
        return client.named(session.toServer());
    }

    public ItemStack stack(ItemType type, int count) {
        return player().user().data().itemStack(type, count);
    }

    public int[] serverTick(Runnable sent) {
        return world.serverTick(sent);
    }

    public void receive(int[] pings) {
        world.receive(pings);
    }

    public int[] openChest() {
        return serverTick(() -> world.openChest(CHEST));
    }

    public int[] setSlot(int containerId, int slot, ItemStack item) {
        return serverTick(() -> world.setSlot(containerId, slot, item));
    }

    public <P extends Packet> void sendToClient(PacketType<P> type, Consumer<P> fields) {
        session.sendToClient(type, fields);
    }

    public <P extends Packet> void send(PacketType<P> type, Consumer<P> fields) {
        session.send(type, fields);
    }

    public <P extends Packet> void send(String label, PacketType<P> type, Consumer<P> fields) {
        client.label(label, session.send(type, fields));
    }

    public void useItem(InteractionHand hand) {
        session.send(Play.Serverbound.USE_ITEM, use -> {
            use.hand(hand);
            use.rotation(new Rotation(0.0F, 0.0F));
        });
    }

    public void playerAction(String label, PlayerAction.Action action) {
        client.label(label, session.send(Play.Serverbound.PLAYER_ACTION, packet -> {
            packet.action(action);
            packet.position(new BlockPosition(0, 0, 0));
            packet.direction(Direction.DOWN);
        }));
    }

    public void tickEnd() {
        world.advanceTick();
        client.label("tick end", session.send(Play.Serverbound.CLIENT_TICK_END, _ -> {}));
    }
}
