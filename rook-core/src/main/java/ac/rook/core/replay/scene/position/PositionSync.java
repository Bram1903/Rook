/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.position;

import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.move.EntityPositionSync;
import ac.rook.protocol.packet.play.clientbound.entity.move.RotateHead;

import java.util.List;

public record PositionSync(SceneContext context) {

    public List<ClientboundPacket> packets(int recordedId, EntityPosition position) {
        int id = context.entityIds().applyAsInt(recordedId);
        EntityPositionSync sync = context.rookProtocol().packet(Play.Clientbound.ENTITY_POSITION_SYNC);
        sync.entityId(id);
        sync.position(position.vector());
        sync.steps(List.of());
        sync.startImmediately(true);
        sync.motion(Vector3d.of(0.0, 0.0, 0.0));
        sync.rotation(position.rotation());
        sync.headYaw(position.headYaw());
        sync.onGround(false);
        // the sync has no head rotation before 26.4
        RotateHead head = context.rookProtocol().packet(Play.Clientbound.ROTATE_HEAD);
        head.entityId(id);
        head.headYaw(position.headYaw());
        return List.of(sync, head);
    }
}
