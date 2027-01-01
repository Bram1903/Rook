/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action;

import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.player.RecordedPlayer;
import ac.rook.core.replay.scene.update.PacketQueue;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.combat.SwingAnimation;
import org.jspecify.annotations.Nullable;

// ServerGamePacketListenerImpl: from 26.3 on a client sends no swing for a use, a stab or a drop
public final class ActionSwings {

    private final RecordedPlayer player;
    private final PacketQueue queue;
    private final boolean unsent;

    ActionSwings(SceneContext context, RecordedWorld world, PacketQueue queue) {
        this.player = new RecordedPlayer(context, world);
        this.queue = queue;
        this.unsent = context.recording().releases().client().isAtLeast(Release.V26_3);
    }

    public void use(InteractionHand hand, ItemStack item) {
        swing(hand, item.get(DataComponentType.INTERACT_ANIMATION));
    }

    public void attack(ItemStack item) {
        swing(InteractionHand.MAIN_HAND, item.get(DataComponentType.ATTACK_ANIMATION));
    }

    // LivingEntity.drop
    public void drop() {
        swing(InteractionHand.MAIN_HAND, null);
    }

    private void swing(InteractionHand hand, @Nullable SwingAnimation animation) {
        if (unsent) {
            queue.add(player.swing(hand, animation));
        }
    }
}
