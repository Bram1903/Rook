/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.user.attachment;

import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.user.ProtocolUser;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;

public final class ConnectionAttachments {
    private static final @Nullable Object[] NO_OBJECTS = new Object[0];
    private static final boolean[] NO_CALLS = new boolean[0];

    private final ProtocolUser user;
    private final Attachments attachments;
    private volatile @Nullable Object[] objects = NO_OBJECTS;
    private volatile boolean[] called = NO_CALLS;
    private volatile int occurred;
    private volatile boolean released;

    public ConnectionAttachments(ProtocolUser user, Attachments attachments) {
        this.user = user;
        this.attachments = attachments;
    }

    public <T> @Nullable T get(Attachment<T> attachment) {
        T found = created(attachment);
        if (found != null || !eventOccurred(attachment) || declined(attachment)) {
            return found;
        }
        return create(attachment);
    }

    private <T> @Nullable T created(Attachment<T> attachment) {
        @Nullable Object[] stored = objects;
        int index = attachment.index();
        Object found = index < stored.length ? stored[index] : null;
        return found == null ? null : attachment.cast(found);
    }

    // a factory reads what belongs to the user's thread, so no other thread creates
    private <T> @Nullable T read(Attachment<T> attachment, boolean onThread) {
        return onThread ? get(attachment) : created(attachment);
    }

    public <T> @Nullable T find(Attachment<T> attachment, boolean onThread) {
        requireThread(attachment, onThread);
        return released ? null : read(attachment, onThread);
    }

    public <T> T require(Attachment<T> attachment, boolean onThread) {
        requireThread(attachment, onThread);
        T found = read(attachment, onThread);
        if (found == null) {
            throw new IllegalStateException(
                    declined(attachment)
                            ? "No attachment for " + user + ", its factory gave null"
                            : "No attachment for " + user + " before " + attachment.event());
        }
        return found;
    }

    private void requireThread(Attachment<?> attachment, boolean onThread) {
        if (!attachment.concurrent() && !onThread) {
            throw new IllegalStateException("Read an attachment of " + user + " on the thread "
                    + Thread.currentThread().getName() + ", use user.execute");
        }
    }

    private boolean eventOccurred(Attachment<?> attachment) {
        return (occurred & attachment.eventBit()) != 0;
    }

    // only the user's thread dispatches an event, and every attachment of it is created before its listeners
    public void onEvent(UserEvent<?> event) {
        int bit = 1 << event.index();
        int before = occurred;
        if ((before & bit) != 0) {
            return;
        }
        occurred = before | bit;
        List<Attachment<?>> all = attachments.all();
        for (int index = 0; index < all.size(); index++) {
            Attachment<?> attachment = all.get(index);
            if (attachment.eventBit() == bit) {
                createOrLog(attachment);
            }
        }
    }

    public void attachLate() {
        attachments.all().forEach(this::attachLate);
    }

    public void attachLate(Attachment<?> attachment) {
        if (eventOccurred(attachment)) {
            createOrLog(attachment);
        }
    }

    private void createOrLog(Attachment<?> attachment) {
        try {
            create(attachment);
        } catch (RuntimeException thrown) {
            attachments.failures().log(Level.WARNING, thrown, () -> "Failed to create an attachment for " + user);
        }
    }

    // an object is put in place whole, by a new array, so a thread that reads it sees all of it
    private synchronized <T> @Nullable T create(Attachment<T> attachment) {
        int index = attachment.index();
        Object found = index < objects.length ? objects[index] : null;
        if (found != null) {
            return attachment.cast(found);
        }
        if (released) {
            throw new IllegalStateException("No attachment for " + user + " after the connection closed");
        }
        if (index < called.length && called[index]) {
            return null;
        }
        // the factory may create other attachments, so both arrays are copied after it
        T created = attachment.create(user);
        boolean[] nextCalled = Arrays.copyOf(called, Math.max(called.length, index + 1));
        nextCalled[index] = true;
        called = nextCalled;
        if (created != null) {
            @Nullable Object[] next = Arrays.copyOf(objects, Math.max(objects.length, index + 1));
            next[index] = created;
            objects = next;
        }
        return created;
    }

    private boolean declined(Attachment<?> attachment) {
        int index = attachment.index();
        boolean[] called = this.called;
        @Nullable Object[] stored = objects;
        return index < called.length && called[index] && (index >= stored.length || stored[index] == null) && !released;
    }

    public synchronized void releaseAll() {
        released = true;
        objects = NO_OBJECTS;
    }
}
