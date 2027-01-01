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
import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.block.property.redstone.ComparatorMode;

import java.util.List;

// BlockSetType and WoodType: doors, gates, buttons, and a comparator
public final class SwitchSounds implements BlockChangeSound {

    private static final String BUTTON = "_button";
    private static final String GATE = "_fence_gate";
    private static final List<String> OPENING = List.of("_trapdoor", "_door", GATE);

    private final ActionPackets packets;

    public SwitchSounds(ActionPackets packets) {
        this.packets = packets;
    }

    @Override
    public boolean play(BlockChange change) {
        if (!change.sameBlock()) {
            return false;
        }
        String block = change.nameAfter();
        if (block.equals("comparator")) {
            boolean subtracts = ComparatorMode.SUBTRACT.equals(change.after().get(BlockProperty.MODE_COMPARATOR));
            packets.at(change.position(), Sounds.named("block.comparator.click"), 0.3F, subtracts ? 0.55F : 0.5F);
        } else if (block.endsWith(BUTTON) && change.turned(BlockProperty.POWERED, true)) {
            boolean stone = block.equals("stone_button") || block.equals("polished_blackstone_button");
            packets.at(
                    change.position(),
                    Sounds.named("block." + (stone ? "stone" : wood(block, "wooden")) + "_button.click_on"),
                    1.0F,
                    1.0F);
        } else {
            OPENING.stream().filter(block::endsWith).findFirst().ifPresent(kind -> open(change, kind));
        }
        return true;
    }

    private void open(BlockChange change, String kind) {
        String set = kind.equals(GATE) ? wood(change.nameAfter(), "") : metal(change.nameAfter());
        String action = change.turned(BlockProperty.OPEN, true) ? ".open" : ".close";
        String name = set.isEmpty() ? kind.substring(1) : set + kind;
        packets.at(change.position(), Sounds.named("block." + name + action), 1.0F, Sounds.between(0.9F, 1.0F));
    }

    private static String metal(String block) {
        if (block.contains("copper")) {
            return "copper";
        }
        return block.startsWith("iron_") ? "iron" : wood(block, "wooden");
    }

    private static String wood(String block, String other) {
        if (block.startsWith("cherry_")) {
            return "cherry_wood";
        }
        if (block.startsWith("bamboo_")) {
            return "bamboo_wood";
        }
        return block.startsWith("crimson_") || block.startsWith("warped_") ? "nether_wood" : other;
    }
}
