/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.block;

public enum BlockKind {
    // BlockCollisions passes over a state whose getCollisionShape is empty
    COLLIDER,
    // a collision shape other than one full block, which BlockCollisions reads box by box
    SHAPED,
    // FluidState.isEmpty is false: water, lava and a waterlogged block
    FLUID,
    // LivingEntity.onClimbable: a state of BlockTags.CLIMBABLE, or a trapdoor open above a ladder
    CLIMBABLE,
    // Block.entityInside calls Entity.makeStuckInBlock: a cobweb, a sweet berry bush and powder snow
    STUCK,
    // PistonStructureResolver.isSticky: a slime or a honey block, which moves the blocks beside it too
    STICKY,
    // PistonBaseBlock, the one block whose triggerEvent moves others
    PISTON,
    // BlockStateBase.hasLargeCollisionShape: BlockKinds.LARGE, which reach into the block beside or below
    LARGE,
    // Portal.Transition.CONFUSION, the one portal that closes the client's screen
    NETHER_PORTAL,
    // Block.getFriction other than 0.6, getSpeedFactor or getJumpFactor other than 1, or a block that bounces
    FACTOR,
    // PotentSulfurBlockEntity.LAUNCH_ENTITY_TICKER, an erupting or continuous potent sulfur
    GEYSER,
    // BlockBehaviour.updateShape may change it
    UPDATES_SHAPE;

    public int bit() {
        return 1 << ordinal();
    }
}
