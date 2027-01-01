/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.use.block.sound;

import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.Sounds;
import ac.rook.core.replay.scene.action.use.block.change.BlockChange;
import ac.rook.protocol.packet.play.clientbound.world.effect.LevelEvent;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.sound.SoundSource;

public final class ToolSounds implements BlockChangeSound {

    private static final String WAXED = "waxed_";
    private static final int GROWN_VINE = 25; // GrowingPlantHeadBlock.MAX_AGE

    private final ActionPackets packets;
    private final Release server;

    public ToolSounds(ActionPackets packets, Release server) {
        this.packets = packets;
        this.server = server;
    }

    @Override
    public boolean play(BlockChange change) {
        String item = change.itemName();
        if (item.endsWith("_axe")) {
            return axe(change);
        }
        if (item.endsWith("_shovel")) {
            return change.nameAfter().equals("dirt_path") && play(change, "item.shovel.flatten", 1.0F);
        }
        if (item.endsWith("_hoe")) {
            return play(change, "item.hoe.till", 1.0F);
        }
        return switch (item) {
            case "honeycomb" -> change.nameAfter().startsWith(WAXED) && wax(change);
            case "flint_and_steel" -> lights(change) && light(change);
            case "shears" ->
                change.turned(BlockProperty.AGE, GROWN_VINE) && play(change, "block.growing_plant.crop", 1.0F);
            case "glass_bottle" -> change.sameBlock() && hive(change);
            default -> false;
        };
    }

    private boolean axe(BlockChange change) {
        if (change.nameAfter().startsWith("stripped_")) {
            return play(change, "item.axe.strip", 1.0F);
        }
        if (change.nameBefore().startsWith(WAXED) && !change.nameAfter().startsWith(WAXED)) {
            return play(change, "item.axe.wax_off", 1.0F) && event(change, LevelEvent.Type.PARTICLES_WAX_OFF);
        }
        return change.nameBefore().contains("copper")
                && !change.sameBlock()
                && play(change, "item.axe.scrape", 1.0F)
                && event(change, LevelEvent.Type.PARTICLES_SCRAPE);
    }

    // before 26.3 the client plays the sound with the event
    private boolean wax(BlockChange change) {
        if (server.isAtLeast(Release.V26_3)) {
            play(change, "item.honeycomb.wax_on", 1.0F);
        }
        return event(change, LevelEvent.Type.PARTICLES_WAX_ON);
    }

    // from 26.4 the player gets it too
    private boolean light(BlockChange change) {
        return server.isAtLeast(Release.V26_4) || play(change, "item.flintandsteel.use", Sounds.between(0.8F, 1.2F));
    }

    private static boolean lights(BlockChange change) {
        return change.nameAfter().endsWith("fire") || change.turned(BlockProperty.LIT, true);
    }

    private boolean hive(BlockChange change) {
        if (change.nameBefore().equals("beehive") || change.nameBefore().equals("bee_nest")) {
            packets.byPlayer(SoundSource.BLOCKS, Sounds.named("item.bottle.fill"));
            return true;
        }
        return false;
    }

    private boolean play(BlockChange change, String sound, float pitch) {
        packets.at(change.position(), Sounds.named(sound), 1.0F, pitch);
        return true;
    }

    private boolean event(BlockChange change, LevelEvent.Type event) {
        packets.event(event, change.position(), 0);
        return true;
    }
}
