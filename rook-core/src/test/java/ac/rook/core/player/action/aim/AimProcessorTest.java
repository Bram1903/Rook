/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.check.type.AimCheck;
import ac.rook.core.entity.EntitySession;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.action.TickActions;
import ac.rook.core.player.action.aim.mouse.AimRotation;
import ac.rook.core.player.action.aim.mouse.MouseSensitivity;
import ac.rook.core.player.action.aim.mouse.RotationDelta;
import ac.rook.core.player.action.aim.target.AimTarget;
import ac.rook.core.player.action.aim.target.TargetOffset;
import ac.rook.core.player.action.aim.target.TargetPosition;
import ac.rook.core.state.TriState;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.codec.collection.IntList;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.movement.Relative;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class AimProcessorTest {

    private static final int COW = 5;
    private static final int BOAT = 6;
    private static final int HOTBAR = 36;
    private static final float STEP = (float) MouseSensitivity.gcd(0.5);

    private final List<String> aimed = new ArrayList<>();
    private final List<Boolean> yawsKnown = new ArrayList<>();
    private final WorldSession world = new WorldSession(Release.V26_4, registry());
    private final EntitySession entities = new EntitySession(world, null);

    private TriState pitchFits = TriState.UNKNOWN;
    private float pitch;
    private AimProcessor aim = world.player().checks().aim();

    @BeforeEach
    void join() {
        world.standAt(0.0, 64.0, 0.0);
        rotate(0.0F, 0.0F);
        rotate(10.0F, 0.0F);
        aimed.clear();
    }

    @Test
    void handsAnAimCheckEveryTickOfTheMouse() {
        rotate(13.0F, 1.5F);
        world.session().tickEnd();

        assertThat(aimed).containsExactly("3.0 1.5", "0.0 0.0");
    }

    @Test
    void handsAnAimCheckNoTickTheServerRotatedThePlayerIn() {
        int[] pings = world.serverTick(() -> world.session()
                .sendToClient(Play.Clientbound.PLAYER_ROTATION, packet -> packet.rotation(new Rotation(90.0F, 0.0F))));
        rotate(11.0F, 0.0F);
        world.receive(pings);
        rotate(90.0F, 0.0F);
        assertThat(aimed).isEmpty();

        rotate(91.0F, 0.0F);
        assertThat(aimed).containsExactly("1.0 0.0");
    }

    @Test
    void hasTheRotationsFromBeforeATeleport() {
        rotate(20.0F, 0.0F);
        teleport(90.0F, Set.of());
        rotate(91.0F, 0.0F);
        rotate(92.0F, 0.0F);

        assertThat(aim.rotations().get(0).byMouse()).isTrue();
        assertThat(aim.rotations().get(2).byMouse()).isFalse();
        assertThat(aim.rotations().get(3).yaw()).isEqualTo(20.0F);
        assertThat(delta(1, 0).byMouse()).isTrue();
        assertThat(delta(3, 0).byMouse()).isFalse();
    }

    @Test
    void countsASetbackAsATickOfTheMouse() {
        rotate(20.0F, 0.0F);
        teleport(0.0F, Set.of(Relative.YAW, Relative.PITCH));
        rotate(21.0F, 0.0F);

        assertThat(delta(2, 0).byMouse()).isTrue();
        assertThat(delta(2, 0).deltaYaw()).isEqualTo(1.0F);
    }

    @Test
    void followsAPlayerAheadOfTheFirstHit() {
        entities.receive(entities.add(COW, EntityType.PLAYER, 0.0, 64.0, 3.0));
        rotate(80.0F, 0.0F);
        rotate(5.0F, 0.0F);
        assertThat(aim.targets().attacked()).isNull();
        assertThat(aim.targets().count()).isEqualTo(1);

        world.session().send(Play.Serverbound.ATTACK, attack -> attack.entityId(COW));
        rotate(0.0F, 0.0F);
        assertThat(aim.actions().get(0).attackedEntity()).isEqualTo(COW);
        assertThat(yawOffset(2, 2)).isCloseTo(80.0, within(0.01));
    }

    @Test
    void readsACrystalForAMomentAfterItIsGone() {
        entities.receive(entities.add(COW, EntityType.END_CRYSTAL, 0.0, 64.0, 3.0));
        rotate(0.0F, 0.0F);
        world.confirmed(() -> world.session()
                .sendToClient(Play.Clientbound.REMOVE_ENTITIES, packet -> packet.entityIds(IntList.of(COW))));
        for (int tick = 0; tick < 10; tick++) {
            rotate(tick, 0.0F);
        }
        AimTarget crystal = aim.targets().find(COW);
        assertThat(crystal.positions().get(0).known()).isFalse();
        assertThat(offset(0, crystal.positions().get(10)).middle().yaw().middle())
                .isCloseTo(9.0, within(0.01));

        for (int tick = 0; tick < 20; tick++) {
            rotate(0.0F, 0.0F);
        }
        assertThat(aim.targets().find(COW)).isNull();
    }

    @Test
    void followsWhatThePlayerAttacksInACrowd() {
        for (int id = 100; id < 110; id++) {
            entities.receive(entities.add(id, EntityType.PLAYER, 0.0, 64.0, 3.0));
        }
        rotate(0.0F, 0.0F);
        int crowd = aim.targets().count();
        for (int id = 100; id < 110; id++) {
            int attacked = id;
            world.session().send(Play.Serverbound.ATTACK, attack -> attack.entityId(attacked));
            rotate(0.0F, 0.0F);
            assertThat(aim.targets().attacked().entityId()).isEqualTo(id);
            assertThat(aim.targets().count()).isEqualTo(crowd);
        }
    }

    @Test
    void measuresFromAClickedBlock() {
        world.confirmed(
                () -> world.setSlot(0, HOTBAR, world.player().user().data().itemStack(ItemType.END_CRYSTAL, 1)));
        world.session().send(Play.Serverbound.USE_ITEM_ON, use -> {
            use.hand(InteractionHand.MAIN_HAND);
            use.hitResult(BlockHitResult.of(new BlockPosition(2, 63, 0), Direction.UP, new Vector3f(0.5F, 1.0F, 0.5F)));
            use.sequence(1);
        });
        rotate(-90.0F, 0.0F);

        TickActions actions = aim.actions().get(0);
        assertThat(actions.usedItemOnBlock()).isTrue();
        assertThat(actions.itemType()).isEqualTo(ItemType.END_CRYSTAL);
        assertThat(offset(0, actions.clickedBlock()).middle().yaw().middle())
                .isCloseTo(-Math.toDegrees(Math.atan2(0.5, 2.5)), within(0.01));
        rotate(-90.0F, 0.0F);
        assertThat(aim.actions().get(0).clickedBlock().known()).isFalse();
    }

    @Test
    void knowsWhenThePlayerReleasedAnItem() {
        world.session().send(Play.Serverbound.PLAYER_ACTION, packet -> {
            packet.action(PlayerAction.Action.RELEASE_USE_ITEM);
            packet.position(new BlockPosition(0, 0, 0));
            packet.direction(Direction.DOWN);
        });
        rotate(0.0F, 0.0F);
        rotate(0.0F, 0.0F);

        assertThat(aim.actions().get(1).releasedItem()).isTrue();
        assertThat(aim.actions().get(0).releasedItem()).isFalse();
    }

    private void teleport(float yaw, Set<Relative> relatives) {
        int[] pings = world.serverTick(() -> world.session().sendToClient(Play.Clientbound.PLAYER_POSITION, packet -> {
            packet.id(9);
            packet.position(Vector3d.of(0.0, 64.0, 0.0));
            packet.motion(Vector3d.of(0.0, 0.0, 0.0));
            packet.rotation(new Rotation(yaw, 0.0F));
            packet.relatives(relatives);
        }));
        world.session().pong(pings[0]);
        float current = relatives.isEmpty() ? yaw : aim.rotations().get(0).yaw();
        world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, packet -> {
            packet.id(9);
            packet.position(Vector3d.of(0.0, 64.0, 0.0));
            packet.rotation(new Rotation(current, 0.0F));
        });
        world.session().pong(pings[1]);
        world.session().tickEnd();
    }

    @Test
    void measuresFromTheMiddleOfTheTargetInEveryTick() {
        attackCow();
        rotate(12.0F, 0.0F);
        rotate(15.0F, 0.0F);

        assertThat(offset(0, 0).middle().yaw().middle()).isCloseTo(15.0, within(0.01));
        assertThat(offset(1, 1).middle().yaw().middle()).isCloseTo(12.0, within(0.01));
    }

    @ParameterizedTest
    @CsvSource({"28.369, 0.0", "17.056, 0.5", "4.194, 1.0"})
    void measuresTheHeightOnTheTarget(float pitch, double height) {
        attackCow();
        rotate(0.0F, pitch);

        assertThat(offset(0, 0).height().middle()).isCloseTo(height, within(0.01));
    }

    // 2.55 blocks ahead, and 0.22 below the eyes
    @Test
    void measuresFromTheNearestPointOfTheHitbox() {
        attackCow();
        rotate(0.0F, 4.931F);

        assertThat(offset(0, 0).nearest().yaw().middle()).isCloseTo(0.0, within(0.01));
        assertThat(offset(0, 0).nearest().pitch().middle()).isCloseTo(0.0, within(0.01));
    }

    @Test
    void knowsNoHeightLookingTheOtherWay() {
        attackCow();
        rotate(180.0F, 0.0F);

        assertThat(offset(0, 0).height().width()).isInfinite();
    }

    // Entity.rideTick sends the rotation ahead of AbstractBoat.positionRider
    @Test
    void knowsNoYawInTheFirstTickOffABoat() {
        entities.receive(entities.add(BOAT, EntityType.OAK_BOAT, 0.0, 64.0, 0.0));
        entities.receive(entities.passengers(BOAT, world.player().user().entityId()));
        rotate(12.0F, 0.0F);
        entities.receive(entities.passengers(BOAT));
        rotate(18.0F, 0.0F);
        rotate(19.0F, 0.0F);

        assertThat(yawsKnown).endsWith(false, false, true);
    }

    @Test
    void checksThePitchNearStraightDown() {
        rotateUntilPitch(80.0F);
        rotatePitch(3.0F);
        assertThat(pitchFits).isEqualTo(TriState.TRUE);

        rotatePitch(2.5F);
        assertThat(pitchFits).isEqualTo(TriState.FALSE);
    }

    // Entity.turn stops the pitch at 90, and a mouse that goes on from there counts from it
    @Test
    void knowsNotHowAMouseThatReachedStraightDownRotated() {
        rotateUntilPitch(80.0F);
        rotate(0.0F, 90.0F);
        assertThat(pitchFits).isEqualTo(TriState.UNKNOWN);
        rotate(0.0F, 90.0F - 4.0F * STEP);
        assertThat(pitchFits).isEqualTo(TriState.TRUE);

        rotateUntilPitch(80.0F);
        rotate(0.0F, 90.0F - 7.0F * STEP);
        assertThat(pitchFits).isEqualTo(TriState.UNKNOWN);
    }

    @Test
    void measuresFromWhereTheTargetWasATickAgo() {
        attackCow();
        rotate(0.0F, 0.0F);
        rotate(0.0F, 0.0F);
        world.confirmed(() -> entities.sync(COW, 1.0, 64.0, 3.0));
        for (int tick = 0; tick < 6; tick++) {
            double before = yawOffset(0, 0);
            rotate(0.0F, 0.0F);
            assertThat(yawOffset(0, 1)).isCloseTo(before, within(1.0E-3));
        }
        assertThat(yawOffset(0, 0)).isCloseTo(Math.toDegrees(Math.atan2(1.0, 3.0)), within(0.01));
        assertThat(yawOffset(0, 7)).isCloseTo(0.0, within(0.01));
    }

    @Test
    void measuresARotationAheadOfTheFirstHit() {
        rotate(80.0F, 0.0F);
        rotate(100.0F, 0.0F);
        attackCow();
        rotate(350.0F, 0.0F);

        assertThat(yawOffset(0, 0)).isCloseTo(-10.0, within(0.01));
        assertThat(yawOffset(1, 0)).isCloseTo(100.0, within(0.01));
        assertThat(yawOffset(2, 0)).isCloseTo(80.0, within(0.01));
    }

    @Test
    void knowsThatRotationsOfAnySizeAddUpToWholeSteps() {
        rotateUntilPitch(20.0F);
        rotatePitch(20.3F);
        rotatePitch(0.0F);
        rotatePitch(-18.3F);
        assertThat(delta(3, 0).pitchFits()).isEqualTo(TriState.TRUE);
        assertThat(delta(3, 0).pitchFitsByChance()).isBetween(0.0, 0.1);
        assertThat(delta(3, 1).pitchFits()).isEqualTo(TriState.FALSE);
        assertThat(delta(1, 0).pitchFits()).isEqualTo(TriState.FALSE);
    }

    @Test
    void knowsNotWhatPassedStraightDownAddsUpTo() {
        rotateUntilPitch(80.0F);
        rotate(0.0F, 90.0F);
        rotate(0.0F, pitch);

        assertThat(delta(2, 0).pitchFits()).isEqualTo(TriState.UNKNOWN);
    }

    @Test
    void knowsWhatThePlayerDidInTheTick() {
        press(Input.EMPTY.withForward(true));
        rotate(10.0F, 0.0F);
        press(Input.EMPTY.withForward(true).withLeft(true));
        attackCow();
        rotate(55.0F, 0.0F);
        press(Input.EMPTY.withForward(true).withBackward(true));
        rotate(55.0F, 0.0F);

        assertThat(aim.actions().get(2).moveYaw()).isCloseTo(10.0, within(0.01));
        assertThat(aim.actions().get(1).moveYaw()).isCloseTo(10.0, within(0.01));
        assertThat(aim.actions().get(0).moving()).isFalse();
        assertThat(aim.actions().get(2).attacked()).isFalse();
        assertThat(aim.actions().get(1).attacked()).isTrue();
    }

    private double yawOffset(int rotationTicksAgo, int targetTicksAgo) {
        return offset(rotationTicksAgo, targetTicksAgo).middle().yaw().middle();
    }

    private TargetOffset offset(int rotationTicksAgo, int targetTicksAgo) {
        return offset(rotationTicksAgo, aim.targets().attacked().positions().get(targetTicksAgo));
    }

    private TargetOffset offset(int rotationTicksAgo, TargetPosition position) {
        TargetOffset offset = new TargetOffset();
        assertThat(aim.offset(rotationTicksAgo, position, offset)).isTrue();
        return offset;
    }

    private RotationDelta delta(int fromTicksAgo, int toTicksAgo) {
        RotationDelta delta = new RotationDelta();
        aim.delta(fromTicksAgo, toTicksAgo, delta);
        return delta;
    }

    private void press(Input keys) {
        world.session().send(Play.Serverbound.PLAYER_INPUT, packet -> packet.input(keys));
    }

    private void rotateUntilPitch(float target) {
        pitch = 0.05F; // 90 is no whole number of steps from here
        rotate(0.0F, pitch);
        Random random = new Random(1L);
        for (int tick = 0; tick < 60; tick++) {
            rotatePitch(random.nextInt(-20, 21));
        }
        rotatePitch(Math.round((target - pitch) / STEP));
    }

    private void rotatePitch(float steps) {
        pitch += steps * STEP;
        rotate(0.0F, pitch);
    }

    private void attackCow() {
        world.confirmed(() -> world.session().sendToClient(Play.Clientbound.ADD_ENTITY, add -> {
            add.entityId(COW);
            add.uuid(new UUID(3L, COW));
            add.entityType(EntityType.COW);
            add.position(Vector3d.of(0.0, 64.0, 3.0));
            add.rotation(new Rotation(0.0F, 0.0F));
            add.motion(Vector3d.of(0.0, 0.0, 0.0));
        }));
        world.session().send(Play.Serverbound.ATTACK, attack -> attack.entityId(COW));
    }

    private void rotate(float yaw, float pitch) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_ROT, move -> move.rotation(new Rotation(yaw, pitch)));
        world.session().tickEnd();
    }

    private CheckRegistry registry() {
        AimCheck check = this::aim;
        CheckInfo info = CheckInfo.of(CheckCategory.COMBAT, "Counting", "Counts what it is handed");
        return new CheckRegistry(List.of(new RegisteredCheck(info, () -> check)));
    }

    private void aim(RookPlayer player, AimProcessor aim) {
        AimRotation rotation = aim.rotations().get(0);
        aimed.add(rotation.deltaYaw() + " " + rotation.deltaPitch());
        yawsKnown.add(rotation.yawKnown());
        pitchFits = rotation.pitchFits();
    }
}
