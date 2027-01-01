/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player.hide;

import ac.rook.core.RookCore;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.recording.Recording;
import ac.rook.plugin.api.HeadlessClient;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.attachment.Attachment;
import ac.rook.protocol.user.pipeline.Position;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.living.LivingEntity;
import ac.rook.protocol.world.entity.data.field.living.Player;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

class HiddenHealthTest {

    private static final CheckRegistry REGISTRY = CheckRegistry.standard();
    private static final int OWN = 1;
    private static final int OTHER = 7;
    private static final int PIG = 8;

    private final HeadlessProtocol platform =
            HeadlessProtocol.start(Logger.getLogger(HiddenHealthTest.class.getName()));
    private final RookProtocol rookProtocol = platform.protocol();
    private final ConfigHolder config = new ConfigHolder(RookConfig.defaults(REGISTRY));
    private final Attachment<RookPlayer> players =
            RookCore.start(rookProtocol, REGISTRY, config, RookCore.Platform.recording(_ -> Recording.none()));
    private final HiddenHealth hidden = new HiddenHealth(players, config);

    static Release[] releases() {
        return new Release[] {Release.V1_21_4, Release.V1_21_11, Release.V26_4};
    }

    @ParameterizedTest
    @MethodSource("releases")
    void sendsARandomHealthOfOtherPlayersAlone(Release release) {
        HeadlessClient client = join(release);

        Set<Float> sent = new HashSet<>();
        for (int count = 0; count < 200; count++) {
            sent.add(health(client, release, OTHER, 6.5F));
        }
        assertThat(sent).hasSizeGreaterThan(10).allMatch(health -> health >= 1.0F && health <= 20.0F);
        assertThat(health(client, release, OTHER, 0.0F)).isZero();
        assertThat(health(client, release, OWN, 6.5F)).isEqualTo(6.5F);
        assertThat(health(client, release, PIG, 6.5F)).isEqualTo(6.5F);
        assertThat(absorption(client, release, OTHER)).isZero();
        assertThat(absorption(client, release, OWN)).isEqualTo(4.0F);
    }

    @ParameterizedTest
    @MethodSource("releases")
    void leavesTheHealthWhereItIsOffOrAnotherPluginHidesIt(Release release) {
        HeadlessClient client = join(release);

        hidden.addPlugin("PolarLoader");
        assertThat(health(client, release, OTHER, 6.75F)).isEqualTo(6.75F);
        hidden.removePlugin("PolarLoader");
        assertThat(health(client, release, OTHER, 6.75F)).isNotEqualTo(6.75F);
        config.swap(RookConfig.of(REGISTRY, Map.of("hide.player-health", "false")));
        assertThat(health(client, release, OTHER, 6.75F)).isEqualTo(6.75F);
    }

    private HeadlessClient join(Release release) {
        rookProtocol.events(Position.CLIENT).register(hidden);
        HeadlessClient client = new HeadlessClient(platform, rookProtocol, release, () -> 0L);
        client.join(new UUID(1, 2), "Steve");
        add(client, OTHER, EntityType.PLAYER);
        add(client, PIG, EntityType.PIG);
        return client;
    }

    private static void add(HeadlessClient client, int id, EntityType type) {
        client.sendToClient(Play.Clientbound.ADD_ENTITY, added -> {
            added.entityId(id);
            added.uuid(new UUID(3, id));
            added.entityType(type);
            added.position(Vector3d.of(0.0, 64.0, 0.0));
            added.rotation(new Rotation(0.0F, 0.0F));
            added.motion(Vector3d.of(0.0, 0.0, 0.0));
        });
    }

    private float health(HeadlessClient client, Release release, int entity, float health) {
        EntityType type = entity == PIG ? EntityType.PIG : EntityType.PLAYER;
        client.sendToClient(Play.Clientbound.SET_ENTITY_DATA, data -> {
            data.entityId(entity);
            data.entityData(type).set(LivingEntity.HEALTH, health);
        });
        return received(client, release, type).getFloatOr(LivingEntity.HEALTH, Float.NaN);
    }

    private float absorption(HeadlessClient client, Release release, int entity) {
        client.sendToClient(Play.Clientbound.SET_ENTITY_DATA, data -> {
            data.entityId(entity);
            data.entityData(EntityType.PLAYER).set(Player.ABSORPTION, 4.0F);
        });
        return received(client, release, EntityType.PLAYER).getFloatOr(Player.ABSORPTION, Float.NaN);
    }

    private EntityData received(HeadlessClient client, Release release, EntityType type) {
        return rookProtocol
                .codec()
                .decode(
                        rookProtocol.codec().data(release),
                        Play.Clientbound.SET_ENTITY_DATA,
                        client.received().getLast())
                .entityData(type);
    }
}
