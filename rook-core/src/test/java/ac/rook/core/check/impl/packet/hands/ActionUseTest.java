/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands;

import ac.rook.core.check.impl.packet.hands.action.ActionUse;
import ac.rook.core.player.action.block.dig.DigSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.state.GameEvent;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ActionUseTest {

    private static final int CRYSTAL = 78;
    private static final float ADVENTURE = 2.0F;

    private DigSession session;
    private int sequence;

    @BeforeEach
    void hideCrystal() {
        session = new DigSession(Release.V1_21_11);
        session.player().hiddenCrystals().start();
        session.placed(DigSession.X, DigSession.Y, DigSession.Z, BlockType.OBSIDIAN);
        session.hotbar(0, ItemType.END_CRYSTAL);
        session.look(DigSession.AT_DIRT);
        session.world()
                .confirmed(() -> session.session().sendToClient(Play.Clientbound.ADD_ENTITY, add -> {
                    add.entityId(CRYSTAL);
                    add.uuid(new UUID(0L, CRYSTAL));
                    add.entityType(EntityType.END_CRYSTAL);
                    add.position(Vector3d.of(DigSession.X + 0.5, DigSession.Y + 1.0, DigSession.Z + 0.5));
                    add.rotation(new Rotation(0.0F, 0.0F));
                    add.motion(Vector3d.of(0.0, 0.0, 0.0));
                }));
        session.tickEnd();
        session.session().send(Play.Serverbound.INTERACT, attack -> {
            attack.entityId(CRYSTAL);
            attack.action(Interact.Action.ATTACK);
        });
        session.swing();
        session.tickEnd();
        session.world()
                .confirmed(() -> session.session().sendToClient(Play.Clientbound.GAME_EVENT, event -> {
                    event.event(GameEvent.Type.CHANGE_GAME_MODE);
                    event.parameter(ADVENTURE);
                }));
        session.tickEnd();
    }

    // a crystal passes on a click in adventure mode, so both hands click the block and use their item
    @Test
    void allowsBothHandsWhereACrystalIsHidden() {
        click(InteractionHand.MAIN_HAND);
        useItem(InteractionHand.MAIN_HAND);
        click(InteractionHand.OFF_HAND);
        useItem(InteractionHand.OFF_HAND);
        session.tickEnd();

        assertThat(session.level(ActionUse.INFO)).isZero();
    }

    @Test
    void flagsAnItemUsedBeforeTheClick() {
        useItem(InteractionHand.MAIN_HAND);
        click(InteractionHand.OFF_HAND);
        session.tickEnd();

        assertThat(session.level(ActionUse.INFO)).isEqualTo(1);
    }

    private void click(InteractionHand hand) {
        int sent = ++sequence;
        session.session().send(Play.Serverbound.USE_ITEM_ON, use -> {
            use.hand(hand);
            use.hitResult(BlockHitResult.of(
                    new BlockPosition(DigSession.X, DigSession.Y, DigSession.Z),
                    Direction.NORTH,
                    new Vector3f(0.5F, 0.5F, 0.0F)));
            use.sequence(sent);
        });
    }

    private void useItem(InteractionHand hand) {
        int sent = ++sequence;
        session.session().send(Play.Serverbound.USE_ITEM, use -> {
            use.hand(hand);
            use.sequence(sent);
            use.rotation(DigSession.AT_DIRT);
        });
    }
}
