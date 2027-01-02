/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle;

import ac.rook.core.entity.EntitySession;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.entity.Interaction;
import org.junit.jupiter.api.Test;

import java.util.Objects;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

// Interaction.onSyncedDataUpdated gives the entity its size, and the server sends none that is the default
class InteractionSeatTest {

    private static final int CHAIR = 7;
    private static final double SEAT = 64.0 - 0.6; // Avatar.DEFAULT_VEHICLE_ATTACHMENT

    private final EntitySession entities = new EntitySession(Release.V1_21_11);

    @Test
    void oneWithoutASizeSeatsAtItsFeet() {
        sit(_ -> {});
        assertSeat(SEAT);
    }

    @Test
    void oneWithAHeightSeatsOnTop() {
        sit(data -> data.set(Interaction.HEIGHT, 0.5F));
        assertSeat(SEAT + 0.5);
    }

    @Test
    void oneWithAWidthHasItsDefaultHeight() {
        sit(data -> data.set(Interaction.WIDTH, 0.5F));
        assertSeat(SEAT + 1.0);
    }

    private void sit(Consumer<EntityData> size) {
        entities.receive(entities.add(CHAIR, EntityType.INTERACTION, 0.5, 64.0, 0.5));
        entities.receive(entities.data(CHAIR, EntityType.INTERACTION, size));
        entities.receive(entities.passengers(CHAIR, player().user().entityId()));
        entities.tickEnds(2);
    }

    private void assertSeat(double y) {
        PossiblePosition seat =
                Objects.requireNonNull(player().vehicle().seat(player().ticks().count()));
        assertThat(seat.minY()).isCloseTo(y, within(1.0E-6));
        assertThat(seat.maxY()).isCloseTo(y, within(1.0E-6));
    }

    private RookPlayer player() {
        return entities.world().player();
    }
}
