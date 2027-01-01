/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.hit;

import ac.rook.core.math.ViewVector;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.pick.Pick;
import ac.rook.core.player.action.block.dig.Dig;
import ac.rook.core.player.action.block.dig.DigPosition;
import ac.rook.core.player.action.block.dig.UnstartedDig;
import ac.rook.core.player.action.block.hit.cast.BlockCast;
import ac.rook.core.player.action.block.hit.cast.BlockHitReasons;
import ac.rook.core.player.action.block.hit.cast.BlockItems;
import ac.rook.core.player.action.block.hit.cast.PickedBlock;
import ac.rook.core.player.action.block.hit.cast.SwingPick;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.border.WorldBorder;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.entity.Attribute;
import org.jspecify.annotations.Nullable;

// where starts, finishes and uses of blocks come in. Each becomes a BlockHit that is decided from the position at once,
// and from the look once the tick has ended
public final class BlockHitTracker {

    private static final double BESIDE_BORDER = 1.0;

    private final RookPlayer player;
    private final BlockHits hits;
    private final Pick pick;
    private final BlockHitReasons reasons;
    private final BlockItems blockItems;
    private final PickedBlock pickedBlock;
    private final SwingPick swingPick;
    private final BlockCast cast;
    private final DigPick unstartedPick = new DigPick();

    public BlockHitTracker(RookPlayer player, Pick pick) {
        this.player = player;
        this.hits = player.blockHits();
        this.pick = pick;
        this.reasons = new BlockHitReasons(player);
        this.blockItems = new BlockItems(player);
        this.pickedBlock = new PickedBlock(player, pick, reasons);
        this.swingPick = new SwingPick(player, pickedBlock);
        this.cast = new BlockCast(pick, player.world().moving());
    }

    public @Nullable BlockHit playerAction(PlayerAction packet) {
        BlockHit.Kind kind = kind(packet.action());
        if (kind == null) {
            return null;
        }
        BlockHit hit = take(kind, packet.x(), packet.y(), packet.z(), packet.direction(), null);
        hit.sequence(packet.sequence());
        return hit;
    }

    private BlockHit take(BlockHit.Kind kind, int x, int y, int z, Direction face, @Nullable BlockHitResult atBorder) {
        long tick = player.ticks().count() + 1;
        BlockHit hit = hits.take(kind, x, y, z, face, tick);
        BlockHitReason atPick = reasons.atPick();
        if (atPick != null) {
            hit.unknown(atPick);
            return hit;
        }
        PossibleBlock block = player.world().block(x, y, z);
        if (BlockHitReasons.pistonMayPush(player.world(), block, x, y, z)) {
            hit.unknown(BlockHitReason.PISTON_MAY_PUSH);
            return hit;
        }
        hit.faceUnknown(reasons.sideUnknown(block, x, y, z));
        hit.block(block).range(blockInteractionRange());
        if (atBorder != null) {
            cast.cutOff(hit, player.world().border(), atBorder);
            hit.faceUnknown(null);
        }
        pick.start(tick);
        cast.fromPosition(hit);
        return hit;
    }

    private double blockInteractionRange() {
        return player.attributes().max(Attribute.BLOCK_INTERACTION_RANGE);
    }

    public BlockHit useItemOn(UseItemOn packet) {
        BlockHitResult result = packet.hitResult();
        BlockHit hit = take(
                BlockHit.Kind.USE_ITEM_ON,
                packet.x(),
                packet.y(),
                packet.z(),
                packet.direction(),
                result != null && result.worldBorderHit() ? result : null);
        hit.ignored(player.pickRules().use(packet, hit.tick()));
        hit.endsUse(blockItems.endsUse(packet.hand()));
        hit.sequence(packet.sequence());
        if (result != null && hit.unknown() == null) {
            cast.updatePoint(hit, result);
        }
        return hit;
    }

    public void tickEnd(long nanos) {
        long tick = player.ticks().count();
        hits.tickEnd(tick);
        BlockHitReason atLook = reasons.atLook();
        for (int index = 0; index < hits.count(); index++) {
            BlockHit hit = hits.get(index);
            if (hit.unhittable()) {
                continue;
            }
            if (atLook != null) {
                hit.unknown(atLook);
            }
            if (hit.unknown() == null) {
                cast.alongLook(hit);
            }
            player.connectionLimits().placements().cancelUnsent(hit, nanos);
        }
        Dig dig = player.dig();
        if (dig.runsThroughTick() && !dig.mayBreakInstantly()) {
            lookAt(hits.digPick(), dig.startSequence(), dig.position(), tick);
            if (hits.digPick().couldPick().isFalse()) {
                dig.swungAway();
            }
        }
        UnstartedDig unstarted = dig.unstarted();
        if (unstarted.swung()) {
            lookAt(unstartedPick, unstarted.startSequence(), unstarted.position(), tick);
            if (unstartedPick.couldPick().canBeTrue()) {
                unstarted.mayBeAtBlock(dig);
            }
        }
        hits.unstartedSwings(swingPick.unstartedSwings());
        hits.usedAtBlock(player.itemUses().usedInAir() && !hits.anyUse() && pickedBlock.certain());
    }

    private void lookAt(DigPick digPick, int startSequence, DigPosition position, long tick) {
        digPick.start(tick, blockInteractionRange());
        BlockHitReason unknown = reasons.atDig();
        if (unknown != null) {
            digPick.unknown(unknown);
            return;
        }
        PossibleBlock dug =
                player.world().blockWithoutPrediction(startSequence, position.x(), position.y(), position.z());
        if (BlockHitReasons.pistonMayPush(player.world(), dug, position.x(), position.y(), position.z())) {
            digPick.unknown(BlockHitReason.PISTON_MAY_PUSH);
            return;
        }
        cast.alongLook(digPick, dug, position.x(), position.y(), position.z());
        digPick.mayPassBorder(mayPassBorder(digPick.range()));
    }

    private boolean mayPassBorder(double range) {
        SentPosition eye = player.positions().previous();
        ViewVector look = pick.viewVector(0);
        WorldBorder border = player.world().border();
        return border.mayBeWithin(eye.x(), eye.z(), BESIDE_BORDER)
                || border.mayBeWithin(eye.x() + look.x() * range, eye.z() + look.z() * range, BESIDE_BORDER);
    }

    // MultiPlayerGameMode.startDestroyBlock and continueDestroyBlock, which name the block and side of the tick's pick
    private static BlockHit.@Nullable Kind kind(PlayerAction.Action action) {
        if (PlayerAction.Action.START_DESTROY_BLOCK.equals(action)) {
            return BlockHit.Kind.START_DESTROY;
        }
        return PlayerAction.Action.STOP_DESTROY_BLOCK.equals(action) ? BlockHit.Kind.STOP_DESTROY : null;
    }
}
