/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity;

import ac.rook.core.math.MutableBox;
import ac.rook.core.math.Span;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class NearContactsTest {

    private static final int SEEDS = 12;
    private static final int TICKS = 400;
    private static final int QUERIES = 6;
    private static final MutableBox EVERYWHERE = MutableBox.of(-1.0E4, -1.0E4, -1.0E4, 1.0E4, 1.0E4, 1.0E4);
    private static final double ROUNDING = 1.0E-12; // the pushes are added up in another order

    private final EntityPush nearPush = new EntityPush();
    private final EntityPush everyPush = new EntityPush();
    private int met;

    @Test
    void findsWhatAWalkOverEveryEntityFinds() {
        for (Release release : List.of(Release.V1_21_4, Release.V1_21_11, Release.V26_4)) {
            for (long seed = 0; seed < SEEDS; seed++) {
                compare(new RandomEntities(release, seed), new Random(seed), release + " seed " + seed);
            }
        }
        assertThat(met).isGreaterThan(SEEDS * TICKS);
    }

    private void compare(RandomEntities random, Random boxes, String name) {
        MutableBox player = MutableBox.of(-0.3, 64.0, -0.3, 0.3, 65.8, 0.3);
        MutableBox box = MutableBox.empty();
        for (int tick = 0; tick < TICKS; tick++) {
            random.tick();
            step(player, boxes);
            if (boxes.nextInt(3) == 0) {
                continue;
            }
            advance(random.tracked());
            for (int query = 0; query < QUERIES; query++) {
                box.set(player).move(boxes.nextGaussian(), boxes.nextGaussian(), boxes.nextGaussian());
                compare(random.tracked(), box, name + " tick " + tick);
            }
        }
    }

    // a query advances what it meets, so the second of two would find less
    private static void advance(Entities entities) {
        List<TrackedEntity> all = new ArrayList<>();
        entities.near(EVERYWHERE, all);
        for (TrackedEntity entity : all) {
            entity.position().currentBounds();
        }
    }

    // a walk, and now and then a teleport past the area
    private static void step(MutableBox player, Random random) {
        double reach = random.nextInt(20) == 0 ? 20.0 : 0.5;
        double x = Math.clamp(player.minX() + (random.nextDouble() - 0.5) * reach, -12.0, 12.0);
        double z = Math.clamp(player.minZ() + (random.nextDouble() - 0.5) * reach, -12.0, 12.0);
        player.move(x - player.minX(), 0.0, z - player.minZ());
    }

    private void compare(Entities entities, MutableBox box, String name) {
        TrackedEntity boat = entities.entity(1);
        boolean collides = entities.mayCollide(box);
        boolean carries = entities.mayCarry(box);
        boolean collidesBoat = entities.mayCollideBoat(box, boat);
        entities.pushOn(box, box, null, nearPush);

        ContactList pushers = new ContactList();
        ContactList colliders = new ContactList();
        collectAll(entities, pushers, colliders);
        assertThat(collides).as("%s collides", name).isEqualTo(colliders.mayCollide(box, null));
        assertThat(carries).as("%s carries", name).isEqualTo(colliders.mayCarry(box, null));
        assertThat(collidesBoat).as("%s collides with a boat", name).isEqualTo(pushers.mayCollide(box, boat));
        everyPush.clear();
        pushers.push(box, box, null, everyPush);
        assertSame(nearPush.x(), everyPush.x(), name);
        assertSame(nearPush.z(), everyPush.z(), name);
        met += collides ? 1 : 0;
    }

    private static void collectAll(Entities entities, ContactList pushers, ContactList colliders) {
        List<TrackedEntity> all = new ArrayList<>();
        entities.near(EVERYWHERE, all);
        for (TrackedEntity entity : all) {
            if (entity.contact() != EntityContact.NONE) {
                pushers.add(entity);
            }
            if (entity.contact().collides()) {
                colliders.add(entity);
            }
        }
    }

    private static void assertSame(Span near, Span every, String name) {
        assertThat(near.min()).as("%s push", name).isCloseTo(every.min(), within(ROUNDING));
        assertThat(near.max()).as("%s push", name).isCloseTo(every.max(), within(ROUNDING));
    }
}
