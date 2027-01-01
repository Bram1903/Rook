/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.violation.level;

import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationConfig;
import ac.rook.core.config.RookConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.StampedLock;

// written on the player's thread alone, and read on any
public final class PlayerLevels {

    private final CheckRegistry registry;
    private final Levels checks;
    private final Levels families;
    private final StampedLock lock = new StampedLock();

    public PlayerLevels(CheckRegistry registry) {
        this.registry = registry;
        this.checks = new Levels(registry.names().count());
        this.families = new Levels(registry.names().count());
    }

    public int level(int index, ViolationConfig config, long nanos) {
        long decay = config.decayNanos(registry.info(index));
        long stamp = lock.tryOptimisticRead();
        int level = checks.at(index, decay, nanos);
        if (!lock.validate(stamp)) {
            stamp = lock.readLock();
            try {
                level = checks.at(index, decay, nanos);
            } finally {
                lock.unlockRead(stamp);
            }
        }
        return level;
    }

    public int vehicleLevel(ViolationConfig config, long nanos) {
        int level = 0;
        for (int index = 0; index < registry.names().count(); index++) {
            CheckInfo check = registry.info(index);
            if (check.forVehicle()) {
                level += checks.at(index, config.decayNanos(check), nanos);
            }
        }
        return level;
    }

    public int raise(int index, ViolationConfig config, long nanos) {
        return raise(checks, index, config.decayNanos(registry.info(index)), nanos);
    }

    private int raise(Levels levels, int index, long decay, long nanos) {
        long stamp = lock.writeLock();
        try {
            return levels.raise(index, decay, nanos);
        } finally {
            lock.unlockWrite(stamp);
        }
    }

    public int raiseFamily(int index, ViolationConfig config, long nanos) {
        return raise(families, registry.names().family(index), config.decayNanos(registry.info(index)), nanos);
    }

    public void set(int index, int level, RookConfig config, long nanos) {
        int family = registry.names().family(index);
        long stamp = lock.writeLock();
        try {
            checks.set(index, level, nanos);
            families.set(family, familyLevel(family, config, nanos), nanos);
        } finally {
            lock.unlockWrite(stamp);
        }
    }

    private int familyLevel(int family, RookConfig config, long nanos) {
        int level = 0;
        for (int index = 0; index < registry.names().count(); index++) {
            if (registry.names().family(index) == family && !config.check(index).punishApart()) {
                level += checks.at(index, config.violations().decayNanos(registry.info(index)), nanos);
            }
        }
        return level;
    }

    public void clear() {
        long stamp = lock.writeLock();
        try {
            checks.clear();
            families.clear();
        } finally {
            lock.unlockWrite(stamp);
        }
    }

    public List<StoredLevel> stored(ViolationConfig config, long nanos) {
        List<StoredLevel> stored = new ArrayList<>();
        for (int index = 0; index < registry.names().count(); index++) {
            CheckInfo check = registry.info(index);
            long decay = config.decayNanos(check);
            if (checks.at(index, decay, nanos) > 0) {
                stored.add(
                        new StoredLevel(false, check.configName(), checks.rawLevel(index), checks.fallingSince(index)));
            }
            if (families.at(index, decay, nanos) > 0) {
                stored.add(new StoredLevel(
                        true, check.checkName().familyKey(), families.rawLevel(index), families.fallingSince(index)));
            }
        }
        return stored;
    }

    public void restore(StoredLevel stored) {
        for (int index = 0; index < registry.names().count(); index++) {
            CheckInfo check = registry.info(index);
            String name = stored.family() ? check.checkName().familyKey() : check.configName();
            if (name.equals(stored.name())) {
                restore(stored.family() ? families : checks, index, stored);
                return;
            }
        }
    }

    private void restore(Levels levels, int index, StoredLevel stored) {
        long stamp = lock.writeLock();
        try {
            levels.set(index, stored.level(), stored.fallingSince());
        } finally {
            lock.unlockWrite(stamp);
        }
    }
}
