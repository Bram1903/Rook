/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.state;

import ac.rook.core.player.connection.transaction.Transactions;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.LongConsumer;
import java.util.function.Predicate;

// what the client holds of a value the server changes: from the ping before a change until the one behind it, it may be
// the old value or the new one
public final class SplitState<T> implements PossibleValues<T> {

    public static final long CONFIRMED = Long.MAX_VALUE;
    private static final long NEVER = -1;

    private final Transactions transactions;
    private final LongConsumer writeConfirmed; // takes the number of each write the client confirmed
    private final List<T> values = new ArrayList<>(); // from the oldest the client may hold to the newest set

    private long oldestPossible;

    @Getter
    private long newestPossible;

    @Getter
    private long newestSet;

    private long lastReplaced; // the number of the last value the client may have that replaces what it set
    private long pendingPing;
    private int confirmedIndex; // where the oldest the client may hold is in values

    // the value the client set itself, which stays possible beside the oldest while that is a write the client may have
    // applied before or after it: one numbered after byClientSince and up to byClientUntil
    private T byClient;
    private long byClientSince;
    private long byClientUntil = NEVER;

    // worked out with each change, as they are read far more often
    private T confirmed;
    private boolean onlyConfirmed = true; // whether the client can only hold the confirmed value
    private boolean newestCompared; // since the last change, as two items take long to compare
    private boolean newestIsConfirmed;

    @Getter
    private long changes;

    public SplitState(Transactions transactions, T value, LongConsumer writeConfirmed) {
        this.transactions = transactions;
        this.writeConfirmed = writeConfirmed;
        this.byClient = value;
        this.confirmed = value;

        values.add(value);
    }

    public void set(T value) {
        if (oldestPossible == newestSet) {
            pendingPing = transactions.lastTransactionSent() + 1;
        }
        long number = ++newestSet;
        values.add(value);
        newestCompared = false;
        if (transactions.allReceived()) {
            mayHold(number);
        } else {
            transactions.queueToPrePing(() -> mayHold(number));
        }
        transactions.queueToPostPing(() -> confirm(number));
    }

    // a value the client ignores where applies is false once it reaches it
    public void setIf(BooleanSupplier applies, T value) {
        set(value);
        long number = newestSet;
        transactions.queueToPrePing(() -> {
            if (!applies.getAsBoolean()) {
                ignore(number);
            }
        });
    }

    // a value after which the client sets none itself, so what it set came before and is gone with it
    public void replace(T value) {
        set(value);
        long number = newestSet;
        transactions.queueToPrePing(() -> lastReplaced = number);
        transactions.queueToPostPing(() -> {
            if (byClientUntil <= number) {
                byClientUntil = NEVER;
                changed();
            }
        });
    }

    // a value the client sets itself, as it sends in a packet: it replaces what the client had, and a write the server
    // sent that the client may not have applied yet may still land after it
    public void setByClient(T value) {
        values.set(confirmedIndex, value);
        byClient = value;
        byClientSince = oldestPossible;
        byClientUntil = newestPossible;
        changed();
    }

    // a value the client may have set itself, or it has what it had. The next write it gets replaces either
    public void mayBeSetByClient(T value) {
        byClient = value;
        byClientSince = oldestPossible - 1;
        byClientUntil = newestPossible;
        changed();
    }

    // what the client sent shows that it applied the one write it may not have applied yet
    public void confirmByClient() {
        if (newestPossible == oldestPossible + 1) {
            confirm(newestPossible);
        }
    }

    // the same for a write by its number. None is applied ahead of the ping before it
    public void confirmByClient(long number) {
        if (number > oldestPossible && number <= newestPossible) {
            confirm(number);
        }
    }

    // what the client sent shows that it is past the value that replaced its own
    public void confirmReplaced() {
        if (lastReplaced > oldestPossible) {
            confirm(lastReplaced);
        }
    }

    // the ping that confirms the oldest change the client has not confirmed, or a later one where another was confirmed
    // since. CONFIRMED where it has the newest value
    public long pendingPing() {
        return oldestPossible == newestSet || newestIsConfirmed() ? CONFIRMED : pendingPing;
    }

    private boolean newestIsConfirmed() {
        if (!newestCompared) {
            newestIsConfirmed = Objects.equals(confirmed, newest());
            newestCompared = true;
        }
        return newestIsConfirmed;
    }

    @Override
    public TriState is(T value) {
        read();
        return onlyConfirmed ? TriState.of(Objects.equals(confirmed, value)) : PossibleValues.super.is(value);
    }

    @Override
    public TriState matches(Predicate<? super T> condition) {
        read();
        return onlyConfirmed ? TriState.of(condition.test(confirmed)) : PossibleValues.super.matches(condition);
    }

    public boolean certain() {
        read();
        if (onlyConfirmed) {
            return true;
        }
        T first = possible(0);
        for (int index = 1; index < possibleCount(); index++) {
            if (possible(index) != first) {
                return false;
            }
        }
        return true;
    }

    // how many values the client may hold, the oldest first
    @Override
    public int possibleCount() {
        read();
        if (onlyConfirmed) {
            return 1;
        }
        int count = (int) (newestPossible - oldestPossible) + 1;
        return byClientPossible() ? count + 1 : count;
    }

    @Override
    public T possible(int index) {
        return index < (int) (newestPossible - oldestPossible) + 1 ? values.get(confirmedIndex + index) : byClient;
    }

    // the oldest value the client may hold, which it certainly holds while no other is possible
    public T confirmed() {
        read();
        return confirmed;
    }

    public boolean newestConfirmed() {
        return onlyConfirmed && oldestPossible == newestSet;
    }

    public T newest() {
        return values.getLast();
    }

    // the first in order of the values the client may hold
    public T min(Comparator<? super T> order) {
        return first(order, -1);
    }

    public T max(Comparator<? super T> order) {
        return first(order, 1);
    }

    private T first(Comparator<? super T> order, int sign) {
        read();
        if (onlyConfirmed) {
            return confirmed;
        }
        int count = possibleCount();
        T first = possible(0);
        for (int index = 1; index < count; index++) {
            if (Integer.signum(order.compare(possible(index), first)) == sign) {
                first = possible(index);
            }
        }
        return first;
    }

    private void read() {
        if (oldestPossible != newestSet) {
            transactions.reads().add(pendingPing());
        }
    }

    // a write applied either side of the client's own leaves both possible, until one applied after it is confirmed
    private boolean byClientPossible() {
        return oldestPossible > byClientSince && oldestPossible <= byClientUntil;
    }

    private void confirm(long number) {
        while (oldestPossible < number) {
            values.set(confirmedIndex++, null);
            oldestPossible++;
        }
        if (confirmedIndex > values.size() / 2) {
            values.subList(0, confirmedIndex).clear();
            confirmedIndex = 0;
        }
        newestPossible = Math.max(newestPossible, number);
        pendingPing = transactions.lastTransactionSent() + 1;
        changed();
        writeConfirmed.accept(number);
    }

    private void ignore(long number) {
        int index = confirmedIndex + (int) (number - oldestPossible);
        values.set(index, values.get(index - 1));
        changed();
    }

    private void mayHold(long number) {
        newestPossible = Math.max(newestPossible, number);
        changed();
    }

    private void changed() {
        confirmed = values.get(confirmedIndex);
        onlyConfirmed = oldestPossible == newestPossible && !byClientPossible();
        newestCompared = false;
        changes++;
    }
}
