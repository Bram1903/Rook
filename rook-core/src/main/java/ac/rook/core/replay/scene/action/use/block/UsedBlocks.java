/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.use.block;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.ActionSwings;
import ac.rook.core.replay.scene.action.block.RecordedBlocks;
import ac.rook.core.replay.scene.action.use.block.change.BlockChange;
import ac.rook.core.replay.scene.action.use.block.change.BlockUse;
import ac.rook.core.replay.scene.action.use.block.sound.BlockChangeSound;
import ac.rook.core.replay.scene.action.use.block.sound.BucketSounds;
import ac.rook.core.replay.scene.action.use.block.sound.PlaceSounds;
import ac.rook.core.replay.scene.action.use.block.sound.SwitchSounds;
import ac.rook.core.replay.scene.action.use.block.sound.ToolSounds;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockChangedAck;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockEvent;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.world.block.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// a used block makes its sound once the server changed it
public final class UsedBlocks implements ScenePart {

    private static final int MAX_WAITING = 256;

    private final SceneContext context;
    private final RecordedWorld world;
    private final RecordedBlocks blocks;
    private final ActionSwings swings;
    private final List<BlockChangeSound> sounds;
    private final CampfireSmoke campfires;
    private final List<BlockUse> waiting = new ArrayList<>();

    public UsedBlocks(SceneContext context, RecordedWorld world, RecordedBlocks blocks, ActionPackets packets) {
        this.context = context;
        this.world = world;
        this.blocks = blocks;
        this.swings = packets.swings();
        this.sounds = List.of(
                new BucketSounds(packets),
                new ToolSounds(packets, context.recording().releases().server()),
                new SwitchSounds(packets),
                new PlaceSounds(context.blockSounds(), packets));
        this.campfires = new CampfireSmoke(packets);
    }

    @Override
    public void onPacket(RecordedPacket packet) {
        if (packet.type().equals(Play.Clientbound.BLOCK_CHANGED_ACK)
                && context.decode(packet, world) instanceof BlockChangedAck ack) {
            handled(ack.sequence());
        } else if (packet.type().equals(Play.Serverbound.USE_ITEM_ON)
                && context.decode(packet, world) instanceof UseItemOn use) {
            use(use);
        } else if (packet.type().equals(Play.Clientbound.OPEN_SCREEN)) {
            swingLast();
        } else if (packet.type().equals(Play.Clientbound.BLOCK_EVENT)
                && context.decode(packet, world) instanceof BlockEvent event
                && !waiting.isEmpty()
                && waiting.getLast().clicked().equals(event.position())) {
            swingLast();
        }
    }

    @Override
    public void update() {
        waiting.removeIf(this::changed);
    }

    // it comes after every block the uses up to it changed
    private void handled(int sequence) {
        update();
        waiting.removeIf(use -> use.sequence() <= sequence);
    }

    private void use(UseItemOn packet) {
        BlockPosition clicked = packet.hitResult().position();
        Map<BlockPosition, BlockState> before = new LinkedHashMap<>();
        for (BlockPosition block :
                List.of(clicked, clicked.relative(packet.hitResult().direction()))) {
            blocks.at(block).ifPresent(state -> before.put(block, state));
        }
        if (waiting.size() == MAX_WAITING) {
            waiting.removeFirst();
        }
        waiting.add(new BlockUse(
                packet.hand(), world.player().inventory().item(packet.hand()), clicked, before, packet.sequence()));
    }

    // a chest or a bell does not change
    private void swingLast() {
        if (!waiting.isEmpty()) {
            BlockUse use = waiting.removeLast();
            swings.use(use.hand(), use.item());
        }
    }

    private boolean changed(BlockUse use) {
        for (Map.Entry<BlockPosition, BlockState> block : use.before().entrySet()) {
            Optional<BlockState> after = blocks.at(block.getKey());
            if (after.isPresent() && !after.get().equals(block.getValue())) {
                BlockChange change = new BlockChange(use, block.getKey(), block.getValue(), after.get());
                sounds.stream().filter(sound -> sound.play(change)).findFirst();
                campfires.show(change);
                swings.use(use.hand(), use.item());
                return true;
            }
        }
        return false;
    }
}
