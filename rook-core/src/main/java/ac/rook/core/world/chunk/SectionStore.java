/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.chunk;

import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.ReleaseBlocks;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.level.chunk.PalettedContainer;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import lombok.Getter;

import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.concurrent.atomic.AtomicReferenceArray;

// shared between threads: players who see the same terrain hold the same sections
public final class SectionStore {

    private static final int STRIPE_BITS = 6;

    @Getter
    private final BlockKinds kinds;

    private final AtomicReferenceArray<Section> singleValues;
    private final Long2ObjectOpenHashMap<StoredSection>[] stripes;
    private final ReferenceQueue<Section> collected = new ReferenceQueue<>();
    private final ThreadLocal<SectionContents> contents = ThreadLocal.withInitial(SectionContents::new);

    @SuppressWarnings({"unchecked", "rawtypes"})
    public SectionStore(ReleaseBlocks blocks) {
        this.kinds = new BlockKinds(blocks);
        this.singleValues = new AtomicReferenceArray<>(kinds.stateCount());
        this.stripes = new Long2ObjectOpenHashMap[1 << STRIPE_BITS];

        for (int stripe = 0; stripe < stripes.length; stripe++) {
            stripes[stripe] = new Long2ObjectOpenHashMap<>();
        }
    }

    public Section section(PalettedContainer<BlockState> states) {
        SectionContents sent = contents.get();
        sent.update(states);
        int stateId = sent.singleValue();
        if (stateId >= 0) {
            return singleValue(stateId);
        }
        removeCollected();
        long hash = sent.hash();
        Long2ObjectOpenHashMap<StoredSection> stripe = stripe(hash);
        synchronized (stripe) {
            StoredSection stored = stripe.get(hash);
            Section section = stored == null ? null : stored.get();
            if (section != null && sent.sameAs(section)) {
                return section;
            }
            section = sent.toSection(kinds);
            if (stored == null || stored.get() == null) {
                stripe.put(hash, new StoredSection(section, hash, collected));
            }
            return section;
        }
    }

    int size() {
        int size = 0;
        for (Long2ObjectOpenHashMap<StoredSection> stripe : stripes) {
            synchronized (stripe) {
                size += stripe.size();
            }
        }
        return size;
    }

    private Section singleValue(int stateId) {
        Section section = singleValues.get(stateId);
        if (section != null) {
            return section;
        }
        Section created = Section.shared(new int[] {stateId}, new long[0], 0, kinds);
        Section existing = singleValues.compareAndExchange(stateId, null, created);
        return existing != null ? existing : created;
    }

    private void removeCollected() {
        Reference<? extends Section> reference;
        while ((reference = collected.poll()) != null) {
            StoredSection stored = (StoredSection) reference;
            Long2ObjectOpenHashMap<StoredSection> stripe = stripe(stored.hash);
            synchronized (stripe) {
                stripe.remove(stored.hash, stored);
            }
        }
    }

    private Long2ObjectOpenHashMap<StoredSection> stripe(long hash) {
        return stripes[(int) (hash >>> Long.SIZE - STRIPE_BITS)];
    }

    private static final class StoredSection extends WeakReference<Section> {

        private final long hash;

        private StoredSection(Section section, long hash, ReferenceQueue<Section> collected) {
            super(section, collected);
            this.hash = hash;
        }
    }
}
