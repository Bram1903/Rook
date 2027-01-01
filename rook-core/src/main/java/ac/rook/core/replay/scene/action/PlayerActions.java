/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.block.RecordedBlocks;
import ac.rook.core.replay.scene.action.dig.PlayerDigs;
import ac.rook.core.replay.scene.action.hurt.ArrowHits;
import ac.rook.core.replay.scene.action.hurt.PlayerHurts;
import ac.rook.core.replay.scene.action.move.PlayerFalls;
import ac.rook.core.replay.scene.action.move.PlayerMoves;
import ac.rook.core.replay.scene.action.move.PlayerSteps;
import ac.rook.core.replay.scene.action.use.UsedEntities;
import ac.rook.core.replay.scene.action.use.block.UsedBlocks;
import ac.rook.core.replay.scene.action.use.item.BrushedBlocks;
import ac.rook.core.replay.scene.action.use.item.FilledItems;
import ac.rook.core.replay.scene.action.use.item.HeldUse;
import ac.rook.core.replay.scene.action.use.item.SwungItems;
import ac.rook.core.replay.scene.action.use.item.ThrownItems;
import ac.rook.core.replay.scene.update.PacketQueue;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.packet.ClientboundPacket;

import java.util.List;

public final class PlayerActions {

    // for the server to change what an action was at
    public static final int MAX_WAIT_TICKS = 40;

    private final PacketQueue queue = new PacketQueue();
    private final List<ScenePart> parts;

    public PlayerActions(SceneContext context, RecordedWorld world) {
        RecordedBlocks blocks = new RecordedBlocks(context, world);
        ActionPackets packets = new ActionPackets(context, world, queue);
        PlayerSteps steps = new PlayerSteps(context, world, blocks, packets);
        PlayerFalls falls = new PlayerFalls(context, blocks, packets);
        PlayerDigs digs = new PlayerDigs(context, world, blocks, packets);

        this.parts = List.of(
                steps,
                digs,
                new PlayerMoves(context, world, List.of(steps, falls, digs)),
                new PlayerHurts(context, world, falls, packets),
                new UsedBlocks(context, world, blocks, packets),
                new FilledItems(context, world, blocks, packets),
                new HeldUse(context, world, packets),
                new BrushedBlocks(context, world, blocks, packets),
                new UsedEntities(context, world, packets),
                new SwungItems(context, world, packets),
                new ThrownItems(context, world, packets),
                new ArrowHits(context, world, packets));
    }

    public void onPacket(RecordedPacket packet) {
        parts.forEach(part -> part.onPacket(packet));
    }

    public List<ClientboundPacket> take() {
        parts.forEach(ScenePart::update);
        return queue.take();
    }
}
