/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.dimensions;

import ac.rook.core.entity.EntityContact;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.world.change.moving.LidPush;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.EntityDimensions;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public final class TrackedDimensions {

    private static final int STAND_TICKS = 7; // PolarBear.tick, 6 to the other end, refreshDimensions a tick later
    private static final int SCALE_TICKS = 1; // LivingEntity.refreshDirtyAttributes, in the tick of the entity
    private static final int PEEK_TICKS = 21; // Shulker.updatePeekAmount, 20, and the box of the tick before
    private static final Box POINT = new Box(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);

    private static final Set<Attribute> ATTRIBUTES = Set.of(Attribute.SCALE);

    private final EntityType type;
    private final GameData data;
    private final Transactions transactions;
    private final SplitState<List<Size>> sizes; // two while a polar bear stands up or down or a shell moves
    private final SizeAnimation standAnimation;
    private final SizeAnimation shellAnimation;
    private final SizeAnimation scaleChange;

    @Getter
    private final PoseChange poseChange = new PoseChange();

    @Getter
    private final SizeAttachments attachments;

    private final PossiblePosition currentBox = new PossiblePosition();
    private final MutableBox largest = MutableBox.of(POINT);

    private double previousScale;
    private float minPeek;
    private float maxPeek;

    private DimensionsContext newest;

    @Getter
    private double sideways;

    @Getter
    private double below;

    @Getter
    private double above;

    private @Nullable Runnable sizeListener;

    public TrackedDimensions(
            EntityType type,
            GameData data,
            Transactions transactions,
            ClientTicks ticks,
            @Nullable Direction direction) {
        DimensionsContext defaults = DimensionsContext.defaults(direction);

        this.type = type;
        this.data = data;
        this.transactions = transactions;
        this.sizes = transactions.splitState(List.of(size(defaults)));
        this.standAnimation = new SizeAnimation(STAND_TICKS, transactions, ticks, this::updateSizes);
        this.shellAnimation = new SizeAnimation(PEEK_TICKS, transactions, ticks, this::endShell);
        this.scaleChange = new SizeAnimation(SCALE_TICKS, transactions, ticks, this::updateSizes);
        this.attachments = new SizeAttachments(this, type, data);
        this.newest = defaults;

        include(sizes.newest());
    }

    private Size size(DimensionsContext context) {
        Box box = box(context);
        if (context.pose().equals(Pose.SITTING)) {
            box = standUpInstantly(box, context);
        }
        EntityDimensions dimensions = data.dimensions(type, context.pose(), context);
        return new Size(context, box, dimensions != null ? dimensions.width() : 0.0F);
    }

    // Shulker.setPos puts one that does not ride in the middle of its block, which here is no part of its size
    private Box box(DimensionsContext context) {
        DimensionsContext sized = type.equals(EntityType.SHULKER) ? context.withPassenger(true) : context;
        Box box = data.boundingBox(type, sized.pose(), sized, 0.0, 0.0, 0.0);
        return box != null ? box : POINT;
    }

    private Box standUpInstantly(Box sitting, DimensionsContext context) {
        return sitting.minmax(box(context.withPose(Pose.STANDING)));
    }

    private void updateSizes() {
        List<Size> updated = possibleSizes();
        sizes.set(updated);
        include(updated);
        if (sizeListener != null) {
            sizeListener.run();
        }
    }

    private List<Size> possibleSizes() {
        if (standAnimation.running()) {
            return List.of(size(withStanding(DimensionsData.STOOD_DOWN)), size(withStanding(DimensionsData.STOOD_UP)));
        }
        if (shellAnimation.running()) {
            return List.of(size(newest.withPeekAmount(minPeek)), size(newest.withPeekAmount(maxPeek)));
        }
        if (scaleChange.running()) {
            return List.of(size(newest.withScale(previousScale)), size(newest));
        }
        return List.of(size(newest));
    }

    private DimensionsContext withStanding(float scale) {
        return newest.withAnimation(scale, newest.poseTime());
    }

    private void include(List<Size> sizes) {
        for (Size size : sizes) {
            Box box = size.box();
            double x = Math.max(-box.minX(), box.maxX());
            double z = Math.max(-box.minZ(), box.maxZ());
            sideways = Math.max(sideways, Math.max(x, z));
            below = Math.max(below, -box.minY());
            above = Math.max(above, box.maxY());
        }
    }

    public void update(EntityData entityData) {
        DimensionsContext context = DimensionsData.apply(newest, entityData, data);
        if (context.standingAnimationScale() != newest.standingAnimationScale()) {
            standAnimation.start();
        }
        if (context.peekAmount() != newest.peekAmount()) {
            moveShell(context.peekAmount());
        }
        set(context);
    }

    private void moveShell(float peekAmount) {
        boolean moving = shellAnimation.running();
        minPeek = Math.min(moving ? minPeek : newest.peekAmount(), peekAmount);
        maxPeek = Math.max(moving ? maxPeek : newest.peekAmount(), peekAmount);
        shellAnimation.start();
    }

    private void endShell() {
        updateSizes();
        transactions.queueToPostPing(this::shrink);
    }

    private void shrink() {
        if (!sizes.newestConfirmed()) {
            transactions.queueToPostPing(this::shrink);
            return;
        }
        sideways = 0.0;
        below = 0.0;
        above = 0.0;
        include(sizes.newest());
    }

    // Shulker.onPeekAmountChange pushes only while the shell moves
    public boolean shellMoves() {
        return shellAnimation.running();
    }

    public void pushWithShell(PossiblePosition at, LidPush push) {
        double scale = maxScale();
        double side = scale / 2.0;
        double reach = (EntityContact.SHELL_PEEK + EntityContact.SHELL_PUSH_PER_TICK) * scale;
        Box shell = Box.of(
                at.minX() - side, at.minY(), at.minZ() - side, at.maxX() + side, at.maxY() + scale, at.maxZ() + side);
        EnumSet<Direction> facings = EnumSet.noneOf(Direction.class);
        for (int index = 0; index < sizeCount(); index++) {
            Direction facing = context(index).attachFace().opposite();
            if (facings.add(facing)) {
                push.push(
                        shell.expandTowards(facing.stepX() * reach, facing.stepY() * reach, facing.stepZ() * reach),
                        facing);
            }
        }
    }

    public double shellPush() {
        return shellMoves() ? EntityContact.SHELL_PUSH_PER_TICK * maxScale() : 0.0;
    }

    private double maxScale() {
        double max = 0.0;
        for (int index = 0; index < sizeCount(); index++) {
            max = Math.max(max, context(index).scale());
        }
        return max;
    }

    private void set(DimensionsContext context) {
        if (!context.equals(newest)) {
            newest = context;
            updateSizes();
        }
    }

    public void update(UpdateAttributes packet) {
        for (UpdateAttributes.AttributeSnapshot snapshot : packet.attributes(ATTRIBUTES)) {
            Double scale = data.attributeRanges().value(snapshot);
            if (scale != null) {
                scale(scale);
            }
        }
    }

    private void scale(double scale) {
        if (scale == newest.scale()) {
            return;
        }
        previousScale = newest.scale();
        scaleChange.start();
        set(newest.withScale(scale));
    }

    public void pose(Pose pose) {
        set(newest.withPose(pose));
    }

    public void passenger(boolean passenger) {
        set(newest.withPassenger(passenger));
    }

    public void onSizeChange(@Nullable Runnable listener) {
        sizeListener = listener;
    }

    public long version() {
        return sizes.changes();
    }

    public double minAbove() {
        double min = Double.POSITIVE_INFINITY;
        for (int index = 0; index < sizeCount(); index++) {
            min = Math.min(min, box(index).maxY());
        }
        return min;
    }

    public int sizeCount() {
        int count = 0;
        for (int index = 0; index < sizes.possibleCount(); index++) {
            count += sizes.possible(index).size();
        }
        return count;
    }

    DimensionsContext context(int index) {
        return sizeAt(index).context();
    }

    private Size sizeAt(int index) {
        int remaining = index;
        for (int each = 0; each < sizes.possibleCount(); each++) {
            List<Size> possible = sizes.possible(each);
            if (remaining < possible.size()) {
                return possible.get(remaining);
            }
            remaining -= possible.size();
        }
        throw new IndexOutOfBoundsException(index);
    }

    public float width(int index) {
        return sizeAt(index).width();
    }

    public Box box(int index) {
        return sizeAt(index).box();
    }

    public Box boundingBox(PossiblePosition position) {
        return boundingBox(position, currentBox).toBox();
    }

    public PossiblePosition boundingBox(PossiblePosition position, PossiblePosition into) {
        largest.set(box(0));
        for (int index = 1; index < sizeCount(); index++) {
            largest.minmax(box(index));
        }
        return into.set(
                position.minX() + largest.minX(),
                position.minY() + largest.minY(),
                position.minZ() + largest.minZ(),
                position.maxX() + largest.maxX(),
                position.maxY() + largest.maxY(),
                position.maxZ() + largest.maxZ());
    }

    public boolean certainlyMeets(PossiblePosition position, AxisAlignedBox box) {
        PossiblePosition certain = certainBox(position, currentBox);
        return certain.minX() < box.maxX()
                && certain.maxX() > box.minX()
                && certain.minY() < box.maxY()
                && certain.maxY() > box.minY()
                && certain.minZ() < box.maxZ()
                && certain.maxZ() > box.minZ()
                && !certain.isInverted();
    }

    public PossiblePosition certainBox(PossiblePosition position, PossiblePosition into) {
        Box box = box(0);
        double minX = box.minX();
        double minY = box.minY();
        double minZ = box.minZ();
        double maxX = box.maxX();
        double maxY = box.maxY();
        double maxZ = box.maxZ();
        for (int index = 1; index < sizeCount(); index++) {
            box = box(index);
            minX = Math.max(minX, box.minX());
            minY = Math.max(minY, box.minY());
            minZ = Math.max(minZ, box.minZ());
            maxX = Math.min(maxX, box.maxX());
            maxY = Math.min(maxY, box.maxY());
            maxZ = Math.min(maxZ, box.maxZ());
        }
        return into.set(
                position.maxX() + minX,
                position.maxY() + minY,
                position.maxZ() + minZ,
                position.minX() + maxX,
                position.minY() + maxY,
                position.minZ() + maxZ);
    }

    // where BlockAttachedEntity.recalculateBoundingBox puts one that is attached to the block at that position
    public PossiblePosition attachedPosition(PossiblePosition block, PossiblePosition into) {
        boolean atBottom = type.equals(EntityType.LEASH_KNOT);
        for (int index = 0; index < sizeCount(); index++) {
            Box box = box(index);
            double x = box.centerX();
            double y = atBottom ? box.minY() : box.centerY();
            double z = box.centerZ();
            if (index == 0) {
                into.set(x, y, z);
            } else {
                into.include(x, y, z);
            }
        }
        return into.set(
                block.minX() + into.minX(),
                block.minY() + into.minY(),
                block.minZ() + into.minZ(),
                block.maxX() + into.maxX(),
                block.maxY() + into.maxY(),
                block.maxZ() + into.maxZ());
    }

    public PossiblePosition largestBox(PossiblePosition position, double margin, PossiblePosition into) {
        return into.set(
                position.minX() - sideways - margin,
                position.minY() - below - margin,
                position.minZ() - sideways - margin,
                position.maxX() + sideways + margin,
                position.maxY() + above + margin,
                position.maxZ() + sideways + margin);
    }

    private record Size(DimensionsContext context, Box box, float width) {}
}
