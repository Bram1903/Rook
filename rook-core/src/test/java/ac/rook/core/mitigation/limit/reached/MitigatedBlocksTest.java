/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.limit.reached;

import ac.rook.core.PlaySession;
import ac.rook.core.check.ViolationLog;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.MitigationTrigger;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// the client has what a cancelled click changed until the ack, so nothing it does with it is a flag of its own
class MitigatedBlocksTest {

    private static final double STEP = 0.1 * 0.98; // LivingEntity.getFrictionInfluencedSpeed on the ground
    private static final double FRICTION = 0.6 * 0.91; // LivingEntity.travelInAir
    private static final double TOP = 66.0;
    private static final double EDGE = 1.29;
    private static final Rotation BACK_AT_THE_EDGE = new Rotation(180.0F, 82.0F);
    private static final BlockPosition SUPPORT = new BlockPosition(0, 65, 0);
    private static final BlockPosition CANCELLED = new BlockPosition(0, 65, 1);
    private static final Vector3f TOP_OF_CANCELLED = new Vector3f(0.5F, 1.0F, 0.57565F);

    private final MitigationTrigger trigger = new MitigationTrigger();
    private final ViolationLog violations = new ViolationLog();
    private final CheckRegistry registry = trigger.registryBeside(CheckRegistry.standard());
    private final ConfigHolder config = new ConfigHolder(config("true"));
    private final PlaySession session = session();
    private final WorldSession world = new WorldSession(session);

    private Input walking = Input.EMPTY.withForward(true);
    private int sequence;
    private double z;
    private double speed;
    private boolean walks;

    @Test
    void aStepOnACancelledBlockSetsBackWithoutAFlag() {
        standOnTheEdge();
        mitigate(Mitigation.BLOCK_PLACE_LONG);
        place(SUPPORT);
        session.tickEnd();

        assertThat(stepReachesServer(TOP, true)).isTrue();
        assertThat(stepReachesServer(TOP, true)).isFalse();

        assertThat(flags()).isEmpty();
        assertThat(setbacks()).isEqualTo(1);
    }

    @Test
    void aClientThatHoldsItsPongsBridgesNowhere() {
        standOnTheEdge();
        mitigate(Mitigation.BLOCK_PLACE_LONG);
        place(SUPPORT);
        session.tickEnd();

        stepReachesServer(TOP, true);
        for (int tick = 0; tick < 10; tick++) {
            assertThat(stepReachesServer(TOP, true)).isFalse();
        }
    }

    @Test
    void aClientThatDeniesTheGroundItStandsOnGetsNoFurther() {
        standOnTheEdge();
        mitigate(Mitigation.BLOCK_PLACE_LONG);
        place(SUPPORT);
        session.tickEnd();

        stepReachesServer(TOP, true);
        for (int tick = 0; tick < 10; tick++) {
            assertThat(stepReachesServer(TOP, false)).isFalse();
        }
    }

    @Test
    void aStepWhereTheBlockIsGoneFlags() {
        standOnTheEdge();
        mitigate(Mitigation.BLOCK_PLACE_LONG);
        place(SUPPORT);
        session.tickEnd();
        world.confirmed(() -> {});
        world.confirmed(() -> {});

        stepReachesServer(TOP, true);
        stepReachesServer(TOP, true);

        assertThat(flags()).isNotEmpty();
    }

    @Test
    void onlyThePlaceNoLookMakesFlags() {
        standOnTheEdge();
        look(new Rotation(180.0F, -80.0F));
        place(SUPPORT);
        session.tickEnd();
        List<String> flagsOfThePlace = flags();

        stepReachesServer(TOP, true);
        assertThat(stepReachesServer(TOP, true)).isFalse();

        assertThat(flagsOfThePlace).isNotEmpty();
        assertThat(flags()).isEqualTo(flagsOfThePlace);
        assertThat(setbacks()).isEqualTo(1);
    }

    @Test
    void onlyTheClickOnAirFlags() {
        standOnTheEdge();
        click(CANCELLED, Direction.UP, new Vector3f(0.5F, 1.0F, 0.5F));
        session.tickEnd();
        List<String> flagsOfThePlace = flags();

        stepReachesServer(TOP, true);
        assertThat(stepReachesServer(TOP, true)).isFalse();

        assertThat(flagsOfThePlace).isNotEmpty();
        assertThat(flags()).isEqualTo(flagsOfThePlace);
        assertThat(setbacks()).isEqualTo(1);
    }

    @Test
    void aBlockAgainstOneNoLookPlacesIsCancelledWithoutAFlag() {
        config.swap(config("false"));
        List<String> flagsOfThePlace = placeWithoutALook();
        look(new Rotation(0.0F, 80.0F));

        byte[] second = click(CANCELLED, Direction.UP, TOP_OF_CANCELLED);
        session.tickEnd();

        assertThat(reachedServer(second)).isFalse();
        assertThat(flags()).isEqualTo(flagsOfThePlace);
    }

    @Test
    void aBlockAgainstItThatNoLookMakesEitherFlags() {
        config.swap(config("false"));
        List<String> flagsOfThePlace = placeWithoutALook();

        byte[] second = click(CANCELLED, Direction.UP, TOP_OF_CANCELLED);
        session.tickEnd();

        assertThat(reachedServer(second)).isFalse();
        assertThat(flags()).hasSizeGreaterThan(flagsOfThePlace.size());
    }

    @Test
    void aClickOnACancelledBlockIsCancelledWithoutAFlag() {
        standOnTheEdge();
        mitigate(Mitigation.BLOCK_PLACE_SHORT);
        place(SUPPORT);
        session.tickEnd();
        look(new Rotation(0.0F, 80.0F));
        session.advanceTo(
                session.nanos() + Mitigation.BLOCK_PLACE_SHORT.duration().toNanos() + 1);
        byte[] second = click(CANCELLED, Direction.UP, TOP_OF_CANCELLED);
        session.tickEnd();

        assertThat(reachedServer(second)).isFalse();
        assertThat(flags()).isEmpty();
    }

    @Test
    void aCancelledCobwebSlowsNobodyDown() {
        world.confirmed(() -> {
            ground();
            world.setSlot(
                    0,
                    36,
                    session.player()
                            .user()
                            .data()
                            .itemStack(new ItemType(Identifier.withDefaultNamespace("cobweb")), 64));
        });
        spawn(64.0, 2.5, new Rotation(0.0F, 90.0F));
        mitigate(Mitigation.BLOCK_PLACE_LONG);
        click(new BlockPosition(0, 63, 2), Direction.UP, new Vector3f(0.5F, 1.0F, 0.5F));
        session.tickEnd();

        assertThat(flags()).isEmpty();
        assertThat(setbacks()).isEqualTo(1);
    }

    @Test
    void aCancelledWallHoldsNobodyBack() {
        world.confirmed(() -> {
            ground();
            world.setSlot(0, 36, session.player().user().data().itemStack(ItemType.DIRT, 64));
        });
        spawn(64.0, 1.65, new Rotation(0.0F, 60.0F));
        mitigate(Mitigation.BLOCK_PLACE_LONG);
        click(new BlockPosition(0, 63, 2), Direction.UP, new Vector3f(0.5F, 1.0F, 0.58531F));
        session.tickEnd();
        assertThat(setbacks()).isZero();

        assertThat(stepReachesServer(64.0, 1.7, true)).isFalse();

        assertThat(flags()).isEmpty();
        assertThat(setbacks()).isEqualTo(1);
    }

    @Test
    void aStepThroughAGateACancelledClickOpenedSetsBackWithoutAFlag() {
        world.confirmed(() -> {
            ground();
            world.block(0, 64, 2, new BlockType(Identifier.withDefaultNamespace("oak_fence_gate")));
        });
        spawn(64.0, 2.0, new Rotation(0.0F, 60.0F));
        mitigate(Mitigation.BLOCK_PLACE_LONG);
        click(new BlockPosition(0, 64, 2), Direction.NORTH, new Vector3f(0.5F, 0.97048F, 0.375F));
        session.tickEnd();

        assertThat(stepReachesServer(64.0, true)).isFalse();

        assertThat(flags()).isEmpty();
        assertThat(setbacks()).isEqualTo(1);
    }

    @Test
    void aStepIntoABlockOfACancelledBreakSetsBackWithoutAFlag() {
        BlockPosition dirt = new BlockPosition(0, 64, 2);
        world.confirmed(() -> {
            ground();
            world.block(0, 64, 2, BlockType.DIRT);
        });
        spawn(64.0, 1.65, new Rotation(0.0F, 72.0F));
        dig(PlayerAction.Action.START_DESTROY_BLOCK, dirt);
        for (int tick = 1; tick < 15; tick++) {
            session.swing(Release.V1_21_11);
            session.tickEnd();
        }
        mitigate(Mitigation.BLOCK_BREAK_LONG);
        dig(PlayerAction.Action.STOP_DESTROY_BLOCK, dirt);
        session.tickEnd();

        assertThat(stepReachesServer(64.0, true)).isFalse();

        assertThat(flags()).isEmpty();
        assertThat(setbacks()).isEqualTo(1);
    }

    // past every mitigation the place itself starts
    private List<String> placeWithoutALook() {
        standOnTheEdge();
        look(new Rotation(180.0F, -80.0F));
        place(SUPPORT);
        session.tickEnd();
        List<String> flags = flags();
        assertThat(flags).isNotEmpty();
        session.advanceTo(
                session.nanos() + Mitigation.BLOCK_PLACE_LONG.duration().toNanos() + 1);
        return flags;
    }

    private RookConfig config(String lastingMitigations) {
        return RookConfig.of(
                registry,
                Map.of(
                        "connection.disconnect-out-of-order",
                        "false",
                        "checks.lasting-mitigations",
                        lastingMitigations));
    }

    private PlaySession session() {
        return new PlaySession(Release.V1_21_11, registry, config, violations, trigger, trigger, true);
    }

    private void standOnTheEdge() {
        world.confirmed(() -> {
            ground();
            world.block(SUPPORT.x(), SUPPORT.y(), SUPPORT.z(), BlockType.DIRT);
            world.setSlot(0, 36, session.player().user().data().itemStack(ItemType.DIRT, 64));
        });
        spawn(TOP, EDGE, BACK_AT_THE_EDGE);
        walking = Input.EMPTY.withBackward(true);
    }

    private void ground() {
        for (int x = -1; x <= 1; x++) {
            for (int chunkZ = -1; chunkZ <= 1; chunkZ++) {
                world.groundChunk(x, chunkZ);
            }
        }
    }

    private void spawn(double y, double startZ, Rotation looking) {
        z = startZ;
        int[] pings = world.serverTick(() -> session.sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(Vector3d.of(0.5, y, z));
            teleport.motion(Vector3d.ZERO);
            teleport.rotation(looking);
            teleport.relatives(Set.of());
        }));
        session.pong(pings[0]);
        session.send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        session.send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(0.5, y, z));
            move.rotation(looking);
        });
        session.pong(pings[1]);
        session.send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        session.send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(0.5, y, z));
            move.rotation(looking);
        });
        session.tickEnd();
        session.send(Play.Serverbound.MOVE_PLAYER_STATUS_ONLY, move -> move.onGround(true));
        session.tickEnd();
        assertThat(flags()).isEmpty();
        assertThat(setbacks()).isZero();
    }

    private void mitigate(Mitigation mitigation) {
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, mitigation);
        session.tickEnd();
    }

    private void look(Rotation rotation) {
        session.send(Play.Serverbound.MOVE_PLAYER_ROT, move -> {
            move.rotation(rotation);
            move.onGround(true);
        });
        session.tickEnd();
    }

    private byte[] place(BlockPosition against) {
        return click(against, Direction.SOUTH, new Vector3f(0.5F, 0.55654F, 1.0F));
    }

    private byte[] click(BlockPosition at, Direction side, Vector3f cursor) {
        int sent = ++sequence;
        byte[] click = session.send(Play.Serverbound.USE_ITEM_ON, use -> {
            use.hand(InteractionHand.MAIN_HAND);
            use.hitResult(BlockHitResult.of(at, side, cursor));
            use.sequence(sent);
        });
        session.swing(Release.V1_21_11);
        return click;
    }

    private void dig(PlayerAction.Action action, BlockPosition at) {
        int sent = ++sequence;
        session.send(Play.Serverbound.PLAYER_ACTION, dig -> {
            dig.action(action);
            dig.position(at);
            dig.direction(Direction.NORTH);
            dig.sequence(sent);
        });
        session.swing(Release.V1_21_11);
    }

    private boolean stepReachesServer(double y, boolean onGround) {
        speed = speed * FRICTION + STEP;
        return stepReachesServer(y, z + speed, onGround);
    }

    private boolean stepReachesServer(double y, double toZ, boolean onGround) {
        if (!walks) {
            session.send(Play.Serverbound.PLAYER_INPUT, input -> input.input(walking));
            walks = true;
        }
        z = toZ;
        byte[] step = session.send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(0.5, y, z));
            move.onGround(onGround);
        });
        session.tickEnd();
        return reachedServer(step);
    }

    private boolean reachedServer(byte[] packet) {
        return session.toServer().stream().anyMatch(sent -> Arrays.equals(sent, packet));
    }

    private List<String> flags() {
        return violations.lines().stream()
                .filter(line -> line.startsWith("flag"))
                .toList();
    }

    private long setbacks() {
        return trigger.calls().stream()
                .filter(call -> call.startsWith("setback"))
                .count();
    }
}
