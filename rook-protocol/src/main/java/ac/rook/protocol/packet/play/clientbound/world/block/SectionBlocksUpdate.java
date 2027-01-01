/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.block;

import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.codec.object.ObjectFieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.position.SectionPositionCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.position.SectionPosition;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.codec.BlockChangeSink;
import ac.rook.protocol.world.block.codec.BlockChanges;
import ac.rook.protocol.world.block.codec.BlockStatesCodecByProtocol;
import ac.rook.protocol.world.block.codec.SectionChangesCodec;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class SectionBlocksUpdate extends ClientboundPacket {
    private static final ObjectField<SectionPosition> SECTION_POSITION = new ObjectField<>(0);
    private static final ObjectField<BlockChanges> CHANGES = new ObjectField<>(2);
    private static final int SECTION_SIZE = 16;

    public SectionBlocksUpdate(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec sectionPosition = SECTION_POSITION.as(new SectionPositionCodec());
        FieldCodecByProtocol changes = CHANGES.as(new BlockStatesCodecByProtocol<>(SectionChangesCodec::new));
        codecs.from(Release.V1_21_4, sectionPosition, changes);
    }

    public SectionPosition sectionPosition() {
        return values.objectAt(SECTION_POSITION);
    }

    public void sectionPosition(SectionPosition sectionPosition) {
        values.set(SECTION_POSITION, sectionPosition);
    }

    public int sectionX() {
        return values.blockCoordinateAt(SECTION_POSITION, Axis.X);
    }

    public int sectionY() {
        return values.blockCoordinateAt(SECTION_POSITION, Axis.Y);
    }

    public int sectionZ() {
        return values.blockCoordinateAt(SECTION_POSITION, Axis.Z);
    }

    public int changeCount() {
        SectionChangesCodec sent = sentChanges();
        return sent != null
                ? sent.count(values.sentBuffer(), values.sentStart(CHANGES))
                : changes().size();
    }

    public void changeCount(int changeCount) {
        values.set(CHANGES, changes().withCount(changeCount));
    }

    public BlockPosition position(int change) {
        BlockChanges changes = changes();
        SectionPosition section = sectionPosition();
        return new BlockPosition(
                section.minBlockX() + changes.x(change),
                section.minBlockY() + changes.y(change),
                section.minBlockZ() + changes.z(change));
    }

    public void position(int change, BlockPosition position) {
        SectionPosition section = sectionPosition();
        int x = position.x() - section.minBlockX();
        int y = position.y() - section.minBlockY();
        int z = position.z() - section.minBlockZ();
        if (outside(x) || outside(y) || outside(z)) {
            throw new IllegalArgumentException(position + " is outside the section " + section);
        }
        values.set(CHANGES, changes().withPosition(change, x, y, z));
    }

    public int x(int change) {
        SectionChangesCodec sent = sentChanges();
        int local = sent != null
                ? sent.x(values.sentBuffer(), sentChange(sent, change))
                : changes().x(change);
        return (sectionX() << 4) + local;
    }

    public int y(int change) {
        SectionChangesCodec sent = sentChanges();
        int local = sent != null
                ? sent.y(values.sentBuffer(), sentChange(sent, change))
                : changes().y(change);
        return (sectionY() << 4) + local;
    }

    public int z(int change) {
        SectionChangesCodec sent = sentChanges();
        int local = sent != null
                ? sent.z(values.sentBuffer(), sentChange(sent, change))
                : changes().z(change);
        return (sectionZ() << 4) + local;
    }

    public BlockState blockState(int change) {
        return changes().state(change);
    }

    public void blockState(int change, BlockState blockState) {
        values.set(CHANGES, changes().withState(change, blockState));
    }

    public int blockStateId(int change) {
        SectionChangesCodec sent = sentChanges();
        return sent != null
                ? sent.stateId(values.sentBuffer(), sentChange(sent, change))
                : changes().stateId(change);
    }

    public void forEachChange(BlockChangeSink sink) {
        SectionChangesCodec sent = sentChanges();
        if (sent != null) {
            sent.walk(values.sentBuffer(), values.sentStart(CHANGES), sectionPosition(), sink);
            return;
        }
        for (int change = 0; change < changeCount(); change++) {
            sink.change(x(change), y(change), z(change), blockStateId(change));
        }
    }

    private static boolean outside(int place) {
        return place < 0 || place >= SECTION_SIZE;
    }

    private BlockChanges changes() {
        if (values.objectOrNull(CHANGES.index()) instanceof BlockChanges changes) {
            return changes;
        }
        return BlockChanges.none(changesCodec().states(), values.created());
    }

    private SectionChangesCodec changesCodec() {
        if (values.fieldCodec(CHANGES) instanceof ObjectFieldCodec<?>(var field, SectionChangesCodec codec)) {
            return codec;
        }
        throw new IllegalStateException("No changes in the packet on this release");
    }

    private @Nullable SectionChangesCodec sentChanges() {
        return values.sent(CHANGES) ? changesCodec() : null;
    }

    private int sentChange(SectionChangesCodec sent, int change) {
        Objects.checkIndex(change, sent.count(values.sentBuffer(), values.sentStart(CHANGES)));
        return values.sentItemStart(CHANGES, change, sent);
    }
}
