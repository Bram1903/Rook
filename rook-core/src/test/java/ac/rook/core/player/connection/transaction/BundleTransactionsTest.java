/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction;

import ac.rook.core.PipelineSession;
import ac.rook.core.check.impl.packet.connection.PongBundle;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.MitigationListener;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.event.Registration;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.BundleDelimiter;
import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.pipeline.Position;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.projectile.FishingHook;
import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.ParticleType;
import ac.rook.protocol.world.sound.SoundEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class BundleTransactionsTest {

    private static final int OWN = 1;
    private static final int OTHER = 9;
    private static final int HOOK = 10;
    private static final long TICK = 50_000_000L;

    private final CheckRegistry registry = CheckRegistry.standard();
    private final PipelineSession session = new PipelineSession(
            Release.V1_21_4,
            registry,
            new ConfigHolder(RookConfig.of(registry, Map.of("connection.disconnect-out-of-order", "false"))),
            MitigationListener.none());
    private final RookPlayer player = session.player();
    private final Map<PacketType<?>, String> names = Map.of(
            Play.Clientbound.BUNDLE_DELIMITER, "delimiter",
            Play.Clientbound.PING, "ping",
            Play.Clientbound.SET_ENTITY_MOTION, "motion",
            Play.Clientbound.EXPLODE, "explosion",
            Play.Clientbound.ENTITY_EVENT, "event");
    private final List<Integer> pings = new ArrayList<>();
    private long nanos;

    @BeforeEach
    void endATick() {
        session.rook().events(Position.CLIENT).after(Play.Clientbound.PING, (packet, context) -> {
            if (!context.cancelled()) {
                pings.add(packet.id());
            }
        });
        serverTick(() -> {});
        pings.forEach(this::pong);
        pings.clear();
        session.toClient().clear();
        session.toServer().clear();
    }

    @Test
    void anotherPluginSeesThePingsInOneBundleWithTheKnockbackAndTheirPongs() {
        motion(OWN);
        assertThat(sent()).containsExactly("delimiter", "ping", "motion", "ping", "delimiter");
        assertThat(player.user().bundleOpen()).isFalse();

        assertThat(pings).hasSize(2).doesNotHaveDuplicates();
        pings.forEach(this::pong);
        assertThat(session.toServer()).hasSize(2);
        assertThat(player.transactions().allReceived()).isTrue();
    }

    @Test
    void knockbackIsAppliedBetweenItsOwnPongs() {
        motion(OWN);
        assertThat(player.velocities().get(0).applied().isFalse()).isTrue();
        pong(pings.get(0));
        assertThat(player.velocities().get(0).applied().isUnknown()).isTrue();
        pong(pings.get(1));
        assertThat(player.velocities().get(0).applied().isTrue()).isTrue();
    }

    @Test
    void anOpenBundleIsNotClosed() {
        session.sendToClient(Play.Clientbound.BUNDLE_DELIMITER, _ -> {});
        motion(OWN);
        assertThat(sent()).containsExactly("delimiter", "ping", "motion", "ping");
        assertThat(player.user().bundleOpen()).isTrue();
    }

    @Test
    void knockbackInsideATickHasItsOwnPingsToo() {
        serverTick(() -> motion(OWN));
        assertThat(sent()).containsExactly("delimiter", "ping", "motion", "ping", "delimiter");
    }

    @Test
    void onlyWhatMovesThePlayerIsSurrounded() {
        motion(OTHER);
        explosion(null);
        assertThat(sent()).containsExactly("motion", "explosion");
        session.toClient().clear();

        explosion(Vector3d.of(0.1, 0.2, 0.0));
        assertThat(sent()).containsExactly("delimiter", "ping", "explosion", "ping", "delimiter");
    }

    @Test
    void aRodThatPullsThePlayerIsSurrounded() {
        serverTick(() -> {
            session.sendToClient(Play.Clientbound.ADD_ENTITY, hook -> {
                hook.entityId(HOOK);
                hook.uuid(new UUID(0, HOOK));
                hook.entityType(EntityType.FISHING_BOBBER);
                hook.position(Vector3d.of(0.0, 0.0, 0.0));
                hook.rotation(new Rotation(0.0F, 0.0F));
                hook.headYaw(0.0F);
                hook.motion(Vector3d.of(0.0, 0.0, 0.0));
                hook.ownerId(OWN);
            });
            session.sendToClient(Play.Clientbound.SET_ENTITY_DATA, data -> {
                data.entityId(HOOK);
                data.entityData(EntityType.FISHING_BOBBER).set(FishingHook.HOOKED_ENTITY, OWN + 1);
            });
        });
        session.toClient().clear();
        event(HOOK, EntityEvent.Type.FISHING_ROD_REEL_IN);
        assertThat(sent()).containsExactly("delimiter", "ping", "event", "ping", "delimiter");
    }

    @Test
    void aFloodGetsNoMorePingsUntilTheNextTick() {
        for (int count = 0; count < 20; count++) {
            motion(OWN);
        }
        assertThat(pings).hasSize(8);
        pings.clear();
        serverTick(() -> motion(OWN));
        assertThat(pings).hasSize(4);
    }

    @Test
    void knockbackWithoutABundleMayBeAppliedUntilTheNextTicksPong() {
        session.sendToClientBetween(Play.Clientbound.SET_ENTITY_MOTION, motion -> {
            motion.entityId(OWN);
            motion.motion(Vector3d.of(0.4, 0.4, 0.0));
        });
        assertThat(pings).isEmpty();
        assertThat(player.velocities().get(0).applied().isUnknown()).isTrue();

        serverTick(() -> {});
        assertThat(player.velocities().get(0).applied().isUnknown()).isTrue();
        pong(pings.getFirst());
        assertThat(player.velocities().get(0).applied().isTrue()).isTrue();
    }

    @Test
    void aPongLeftOutIsOutOfOrder() {
        motion(OWN);
        pong(pings.get(1));
        assertThat(player.transactions().pongOutOfOrder()).isTrue();
    }

    @Test
    void aTickBetweenThePongsOfABundleFlagsOnce() {
        motion(OWN);
        pong(pings.get(0));
        session.send(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        pong(pings.get(1));
        pong(pings.get(1));
        assertThat(violations()).isOne();
    }

    @Test
    void ticksAroundABundleDoNotFlag() {
        for (int bundle = 0; bundle < 3; bundle++) {
            motion(OWN);
            session.send(Play.Serverbound.CLIENT_TICK_END, _ -> {});
            pings.forEach(this::pong);
            pings.clear();
        }
        assertThat(violations()).isZero();
    }

    // the delimiter, the first ping and the second
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void aBundleThatLostAPacketToAnotherPluginDoesNotFlag(int lost) {
        AtomicInteger passed = new AtomicInteger();
        for (PacketType<?> type : List.of(Play.Clientbound.BUNDLE_DELIMITER, Play.Clientbound.PING)) {
            session.rook().events(Position.CLIENT).listen(type, (_, context) -> {
                if (passed.getAndIncrement() == lost) {
                    context.cancel();
                }
            });
        }
        motion(OWN);
        tickBetweenPongs();
        assertThat(violations()).isZero();

        motion(OWN);
        tickBetweenPongs();
        assertThat(violations()).isOne();
    }

    @Test
    void anotherPluginsBundleHalfwayThroughDoesNotFlag() {
        Registration ending = session.rook()
                .events(Position.CLIENT)
                .listen(Play.Clientbound.SET_ENTITY_MOTION, (_, context) -> {
                    BundleDelimiter delimiter = session.rook().packet(Play.Clientbound.BUNDLE_DELIMITER);
                    context.sendAhead(delimiter);
                    context.sendBehind(delimiter);
                });
        motion(OWN);
        ending.unregister();
        assertThat(pings).hasSize(2);
        tickBetweenPongs();
        assertThat(violations()).isZero();
    }

    @Test
    void aBundleAheadOfTheFirstPongDoesNotFlag() {
        PipelineSession joining = new PipelineSession(Release.V1_21_4, registry);
        List<Integer> sent = new ArrayList<>();
        joining.rook().events(Position.CLIENT).after(Play.Clientbound.PING, (packet, _) -> sent.add(packet.id()));
        joining.sendToClient(Play.Clientbound.SET_ENTITY_MOTION, motion -> {
            motion.entityId(OWN);
            motion.motion(Vector3d.of(0.4, 0.4, 0.0));
        });
        assertThat(sent).hasSize(2);
        joining.send(Play.Serverbound.PONG, pong -> pong.id(sent.get(0)));
        joining.send(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        joining.send(Play.Serverbound.PONG, pong -> pong.id(sent.get(1)));
        assertThat(joining.player().transactions().tickInBundle()).isFalse();
    }

    private void tickBetweenPongs() {
        for (int id : List.copyOf(pings)) {
            pong(id);
            session.send(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        }
        pings.clear();
    }

    private int violations() {
        return player.violations().level(registry.infos().indexOf(PongBundle.INFO), nanos);
    }

    private void serverTick(Runnable packets) {
        nanos += TICK;
        session.advanceTo(nanos);
        session.serverTickStart();
        packets.run();
        session.serverTickEnd();
    }

    private void motion(int entity) {
        session.sendToClient(Play.Clientbound.SET_ENTITY_MOTION, motion -> {
            motion.entityId(entity);
            motion.motion(Vector3d.of(0.4, 0.4, 0.0));
        });
    }

    private void explosion(Vector3d knockback) {
        session.sendToClient(Play.Clientbound.EXPLODE, explosion -> {
            explosion.position(Vector3d.of(0.0, 0.0, 0.0));
            explosion.playerKnockback(knockback);
            explosion.explosionParticle(Particle.of(ParticleType.EXPLOSION));
            explosion.explosionSound(SoundEvent.ITEM_SHEARS_SNIP);
        });
    }

    private void event(int entity, EntityEvent.Type type) {
        session.sendToClient(Play.Clientbound.ENTITY_EVENT, event -> {
            event.entityId(entity);
            event.event(type);
        });
    }

    private void pong(int id) {
        session.send(Play.Serverbound.PONG, pong -> pong.id(id));
    }

    private List<String> sent() {
        return session.toClient().stream().map(this::name).toList();
    }

    // a packet's id is its first byte in play
    private String name(byte[] packet) {
        return names.entrySet().stream()
                .filter(entry -> packet[0] == player.user().data().packetId(entry.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse("other");
    }
}
