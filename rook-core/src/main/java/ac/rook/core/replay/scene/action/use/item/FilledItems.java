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
import ac.rook.core.replay.scene.action.PlayerActions;
import ac.rook.core.replay.scene.action.Sounds;
import ac.rook.core.replay.scene.action.block.RecordedBlocks;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.sound.SoundSource;
import org.jspecify.annotations.Nullable;

import java.util.Map;

public final class FilledItems implements ScenePart {

    private static final Map<String, Filled> BY_ITEM = Map.of(
            "water_bucket", new Filled("bucket", SoundSource.PLAYERS, "item.bucket.fill"),
            "lava_bucket", new Filled("bucket", SoundSource.PLAYERS, "item.bucket.fill_lava"),
            "powder_snow_bucket", new Filled("bucket", SoundSource.PLAYERS, "item.bucket.fill_powder_snow"),
            "potion", new Filled("glass_bottle", SoundSource.NEUTRAL, "item.bottle.fill"));

    private final SceneContext context;
    private final RecordedWorld world;
    private final RecordedBlocks blocks;
    private final ActionPackets packets;
    private final ActionSwings swings;
    private @Nullable String used;
    private int waited;
    private boolean cauldron;

    public FilledItems(SceneContext context, RecordedWorld world, RecordedBlocks blocks, ActionPackets packets) {
        this.context = context;
        this.world = world;
        this.blocks = blocks;
        this.packets = packets;
        this.swings = packets.swings();
    }

    @Override
    public void onPacket(RecordedPacket packet) {
        if (packet.type().equals(Play.Serverbound.CLIENT_TICK_END)) {
            cauldron = false;
            if (++waited > PlayerActions.MAX_WAIT_TICKS) {
                used = null;
            }
        } else if (packet.type().equals(Play.Serverbound.USE_ITEM_ON)
                && context.decode(packet, world) instanceof UseItemOn use) {
            cauldron = blocks.at(use.hitResult().position())
                    .filter(block -> block.type().identifier().path().endsWith("cauldron"))
                    .isPresent();
        } else if (packet.type().equals(Play.Serverbound.USE_ITEM) && !cauldron) {
            used = item();
            waited = 0;
        }
    }

    @Override
    public void update() {
        String now = item();
        if (used == null || now.equals(used)) {
            return;
        }
        Filled filled = BY_ITEM.get(now);
        if (filled != null && filled.from().equals(used)) {
            packets.byPlayer(filled.source(), Sounds.named(filled.sound()));
            swings.use(InteractionHand.MAIN_HAND, world.player().inventory().mainHand());
        }
        used = null;
    }

    private String item() {
        return world.player().inventory().mainHand().type().identifier().path();
    }

    private record Filled(String from, SoundSource source, String sound) {}
}
