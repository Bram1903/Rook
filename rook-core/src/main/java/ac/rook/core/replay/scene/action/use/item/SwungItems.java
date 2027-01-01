/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.use.item;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.ActionSwings;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.inventory.Cooldown;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.equipment.Equippable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

// the items whose Item.use succeeds with a swing
public final class SwungItems implements ScenePart {

    private static final Set<PlayerAction.Action> DROPS =
            Set.of(PlayerAction.Action.DROP_ITEM, PlayerAction.Action.DROP_ALL_ITEMS);
    private static final Set<String> SWUNG = Set.of(
            "blue_egg",
            "brown_egg",
            "egg",
            "ender_eye",
            "ender_pearl",
            "experience_bottle",
            "fishing_rod",
            "lingering_potion",
            "map",
            "snowball",
            "splash_potion",
            "wind_charge",
            "writable_book",
            "written_book");
    private static final int MAX_COOLDOWNS = 1024;

    private final SceneContext context;
    private final RecordedWorld world;
    private final ActionSwings swings;
    private final Map<Identifier, Integer> cooldownEnds = new HashMap<>();
    // as it was before a drop, since the recorded inventory follows at once
    private ItemStack mainHand;
    private int ticks;

    public SwungItems(SceneContext context, RecordedWorld world, ActionPackets packets) {
        this.context = context;
        this.world = world;
        this.swings = packets.swings();
        this.mainHand = world.player().inventory().mainHand();
    }

    @Override
    public void onPacket(RecordedPacket packet) {
        if (packet.type().equals(Play.Serverbound.CLIENT_TICK_END)) {
            ticks++;
        } else if (packet.type().equals(Play.Serverbound.USE_ITEM)
                || packet.type().equals(Play.Serverbound.PLAYER_ACTION)
                || packet.type().equals(Play.Clientbound.COOLDOWN)) {
            onPacket(context.decode(packet, world));
        }
    }

    @Override
    public void update() {
        mainHand = world.player().inventory().mainHand();
    }

    private void onPacket(Packet packet) {
        if (packet instanceof Cooldown cooldown && cooldownEnds.size() < MAX_COOLDOWNS) {
            cooldownEnds.put(cooldown.cooldownGroup(), ticks + cooldown.duration());
        } else if (packet instanceof UseItem use) {
            ItemStack item = world.player().inventory().item(use.hand());
            if (swung(item) && ticks >= cooldownEnds.getOrDefault(item.type().identifier(), 0)) {
                swings.use(use.hand(), item);
            }
        } else if (packet instanceof PlayerAction action && DROPS.contains(action.action()) && !mainHand.isEmpty()) {
            swings.drop();
        }
    }

    private static boolean swung(ItemStack item) {
        Equippable equippable = item.get(DataComponentType.EQUIPPABLE);
        return equippable != null && equippable.swappable()
                || SWUNG.contains(item.type().identifier().path());
    }
}
