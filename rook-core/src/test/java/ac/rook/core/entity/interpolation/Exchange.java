/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation;

import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.SteppedPath;
import ac.rook.core.entity.update.UpdateTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.movement.Relative;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

final class Exchange {

    record Sent(EntityUpdate update, long count, long handledBefore) {}

    record Resize(double scale, long ping, long count, long handledBefore) {}

    private static final Rotation[] ROTATIONS = {new Rotation(0.0F, 0.0F), new Rotation(90.0F, 10.0F)};

    final List<Sent> updates = new ArrayList<>();
    final List<Resize> resizes = new ArrayList<>();
    final List<Long> receivedAfter = new ArrayList<>();
    final long counts;
    final double startX;
    final double startZ;
    private long pongsArrived;

    private Exchange(long counts, double startX, double startZ) {
        this.counts = counts;
        this.startX = startX;
        this.startZ = startZ;
    }

    static Exchange random(Random random, Simulated kind, boolean ticksKnown) {
        return random(random, kind, ticksKnown, 40 + random.nextInt(80), false);
    }

    // a walk of moves with a rotation or a sync between them, and a while in which it only turns
    static Exchange moving(Random random, Simulated kind, boolean ticksKnown) {
        return random(random, kind, ticksKnown, 300, true);
    }

    private static Exchange random(Random random, Simulated kind, boolean ticksKnown, int counts, boolean moving) {
        Release release = kind.release();
        double x = random.nextInt(100) - 50.0;
        double z = random.nextInt(100) - 50.0;
        Exchange exchange = new Exchange(counts, x, z);
        List<Long> sentAt = new ArrayList<>();
        long lastHandled = 0;
        int pace = 1 + random.nextInt(2);
        for (long count = 0; count < exchange.counts - 6; count++) {
            int updates = random.nextInt(10) < 4 ? 1 + random.nextInt(2) : 0;
            if (moving) {
                updates = count % pace == 0 ? 1 : 0;
            }
            if (random.nextInt(10) < 7) {
                sentAt.add(count);
            }
            for (int index = 0; index < updates; index++) {
                int ping = sentAt.size();
                EntityUpdate update = kind.alongTrack()
                        ? AlongTrack.update(random, ping, (int) count + 1, x, z)
                        : exchange.update(random, release, ping, (int) count + 1, x, z, moving);
                if (update instanceof EntityUpdate.Move move) {
                    x = move.x();
                    z = move.z();
                } else if (update instanceof EntityUpdate.MinecartSteps steps && steps.size() > 0) {
                    x = steps.x(steps.size() - 1);
                    z = steps.z(steps.size() - 1);
                } else if (update instanceof EntityUpdate.SteppedMove move) {
                    x = move.path().endX();
                    z = move.path().endZ();
                }
                if (ticksKnown || random.nextBoolean()) {
                    sentAt.add(count);
                }
                exchange.updates.add(new Sent(update, count, 0));
            }
        }
        sentAt.add(exchange.counts - 6);
        long received = 0;
        for (long sent : sentAt) {
            long delay = ticksKnown
                    ? 0
                    : random.nextInt(10) < 6
                            ? 0
                            : random.nextInt(10) < 8 ? 1 + random.nextInt(3) : 5 + random.nextInt(25);
            received = Math.max(received, sent + delay);
            exchange.receivedAfter.add(received);
        }
        for (int index = 0; index < exchange.updates.size(); index++) {
            Sent sent = exchange.updates.get(index);
            long ping = sent.update().ping();
            long earliest = Math.max(sent.count() + 1, ping == 0 ? 0 : exchange.receivedAfter.get((int) ping - 1) + 1);
            long latest = exchange.receivedAfter.get((int) ping) + 1;
            long from = Math.max(earliest, lastHandled);
            lastHandled = from + (long) random.nextInt((int) (latest - from + 1));
            exchange.updates.set(index, new Sent(sent.update(), sent.count(), lastHandled));
        }
        exchange.resize(random, sentAt);
        return exchange;
    }

    private void resize(Random random, List<Long> sentAt) {
        long lastHandled = 0;
        for (int ping = 1; ping < sentAt.size(); ping++) {
            if (random.nextInt(8) != 0) {
                continue;
            }
            long count = sentAt.get(ping - 1);
            long earliest = Math.max(Math.max(count + 1, receivedAfter.get(ping - 1) + 1), lastHandled);
            long latest = receivedAfter.get(ping) + 1;
            lastHandled = earliest + (long) random.nextInt((int) (latest - earliest + 1));
            resizes.add(new Resize(0.5 + random.nextInt(7) / 4.0, ping, count, lastHandled));
        }
    }

    long pongsArrived() {
        return pongsArrived;
    }

    void arriveBy(long count) {
        while (pongsArrived < receivedAfter.size() && receivedAfter.get((int) pongsArrived) <= count) {
            pongsArrived++;
        }
    }

    UpdateTicks ticks() {
        return new UpdateTicks(
                ping -> ping <= 0
                        ? 0
                        : ping <= pongsArrived ? receivedAfter.get((int) ping - 1) + 1 : Transactions.NOT_RECEIVED,
                _ -> true);
    }

    private EntityUpdate update(
            Random random, Release release, int ping, int tick, double x, double z, boolean moving) {
        Rotation rotation = ROTATIONS[random.nextInt(ROTATIONS.length)];
        int kind = moving && random.nextInt(10) > 0 ? 10 + random.nextInt(10) : random.nextInt(moving ? 6 : 20);
        double nextX = x + random.nextInt(40) / 8.0 - 2.5;
        double nextZ = z + random.nextInt(40) / 8.0 - 2.5;
        boolean onlyTurns = moving && tick / 60 % 3 == 1;
        if (onlyTurns || kind < 3) {
            return new EntityUpdate.Rotate(rotation, ping, tick);
        }
        if (kind < 5) {
            return new EntityUpdate.Move(x, 64.0, z, rotation, ping, tick);
        }
        if (kind < 7) {
            boolean far = release.equals(Release.V1_21_4) && random.nextBoolean();
            double syncX = far ? x + 100.0 : nextX;
            return new EntityUpdate.Sync(syncX, 64.0, nextZ, null, rotation, ping, tick);
        }
        if (kind < 8) {
            return new EntityUpdate.Teleport(nextX, 64.0, nextZ, Set.of(), rotation, ping, tick);
        }
        if (kind < 9) {
            return new EntityUpdate.Teleport(0.5, 64.0, -0.5, Set.of(Relative.X, Relative.Z), rotation, ping, tick);
        }
        if (kind < 13 && release.protocol().isAtLeast(Release.V26_3)) {
            return new EntityUpdate.SteppedMove(stepped(random, x, z, release), rotation, ping, tick);
        }
        return new EntityUpdate.Move(nextX, 64.0, nextZ, rotation, ping, tick);
    }

    private static SteppedPath stepped(Random random, double x, double z, Release release) {
        int steps = 1 + random.nextInt(3);
        double[] positions = new double[steps * 3];
        int[] ticks = new int[steps];
        for (int step = 0; step < steps; step++) {
            positions[step * 3] = x + random.nextInt(24) / 8.0 - 1.5;
            positions[step * 3 + 1] = 64.0;
            positions[step * 3 + 2] = z + random.nextInt(24) / 8.0 - 1.5;
            ticks[step] = 1 + random.nextInt(3);
        }
        boolean startImmediately = release.protocol().isAtLeast(Release.V26_4) && random.nextInt(4) == 0;
        return new SteppedPath(positions, ticks, startImmediately);
    }
}
