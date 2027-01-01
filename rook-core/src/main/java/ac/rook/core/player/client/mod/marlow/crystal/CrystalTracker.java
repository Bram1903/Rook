/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.marlow.crystal;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.level.LevelListener;
import ac.rook.core.state.TriState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockChangedAck;
import ac.rook.protocol.world.entity.EntityType;

// KeptCrystals of Marlow's Crystal Optimizer: a hit that breaks an end crystal hides it for the tick of the hit and the
// 29 behind it, or until the server acknowledged a block change the client made since the hit
public final class CrystalTracker implements LevelListener {

    private final RookPlayer player;
    private final HiddenCrystals crystals;
    private final CrystalDamage damage;
    private final PossiblePosition box = new PossiblePosition();
    private int sequence;
    private int level;

    public CrystalTracker(RookPlayer player) {
        this.player = player;
        this.crystals = player.hiddenCrystals();
        this.damage = new CrystalDamage(player);
    }

    // BlockStatePredictionHandler.currentSequenceNr, as the client last sent it
    public void predicted(int sequence) {
        this.sequence = Math.max(this.sequence, sequence);
    }

    // behind the click itself, which still met the crystal
    public void attack(int targetId) {
        TrackedEntity target = crystals.started() ? player.entities().entityOrRemoving(targetId) : null;
        if (target == null || !EntityType.END_CRYSTAL.equals(target.type())) {
            return;
        }
        long tick = player.ticks().count() + 1;
        TriState hides = damage.breaksCrystal().and(insideBorder(target, tick));
        if (hides.canBeTrue()) {
            crystals.hit(targetId, tick, sequence, hides.isTrue());
        }
    }

    public void blockChangedAck(BlockChangedAck packet, AfterContext context) {
        if (context.cancelled() || !crystals.started()) {
            return;
        }
        int sentLevel = level;
        int acknowledged = packet.sequence();
        player.queueToPrePing(() -> {
            if (level == sentLevel) {
                crystals.mayAcknowledge(acknowledged);
            }
        });
        player.queueToPostPing(() -> {
            if (level == sentLevel) {
                crystals.acknowledged(acknowledged);
            }
        });
    }

    @Override
    public void newLevel() {
        level++;
        sequence = 0;
        crystals.newLevel();
    }

    private TriState insideBorder(TrackedEntity target, long tick) {
        target.boundingBox(tick, box);
        double x = Math.floor(box.centerX());
        double z = Math.floor(box.centerZ());
        return player.world().border().isWithinBounds(x, z);
    }
}
