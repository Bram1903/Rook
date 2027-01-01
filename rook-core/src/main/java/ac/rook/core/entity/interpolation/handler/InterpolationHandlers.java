/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.handler;

import ac.rook.core.entity.interpolation.InterpolatedTypes;
import ac.rook.core.entity.interpolation.handler.steps.NewMinecartInterpolationHandler;
import ac.rook.core.entity.interpolation.handler.target.LinearInterpolationHandler;
import ac.rook.core.entity.interpolation.handler.target.SteppedInterpolationHandler;
import ac.rook.core.entity.interpolation.handler.target.WeightedInterpolationHandler;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.state.TriState;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;

import java.util.function.Function;

// the handler vanilla gives each kind of entity
public final class InterpolationHandlers {

    private static final PossiblePosition ORIGIN =
            new PossiblePosition(); // InterpolationHandler.InterpolationData, Vec3.ZERO

    private final Protocol protocol;
    private final GameData data;
    private final InterpolatedTypes types;

    public InterpolationHandlers(Protocol protocol, GameData data, Function<Identifier, TriState> enabledFeatures) {
        this.protocol = protocol;
        this.data = data;
        this.types = new InterpolatedTypes(protocol, data, enabledFeatures);
    }

    public InterpolationHandler create(EntityType type, PossiblePosition position) {
        return create(type, position, ORIGIN);
    }

    public InterpolationHandler create(EntityType type, PossiblePosition position, PossiblePosition target) {
        if (types.living(type)) {
            return living(type, position, target);
        }
        if (types.followsTrack(type)) {
            return new NewMinecartInterpolationHandler(position);
        }
        if (types.boatOrMinecart(type)) {
            return new LinearInterpolationHandler(protocol, position, target, types.interpolationTicks(type));
        }
        return new NoOpInterpolationHandler(position);
    }

    private InterpolationHandler living(EntityType type, PossiblePosition position, PossiblePosition target) {
        int ticks = types.interpolationTicks(type);
        if (protocol.isAtLeast(Release.V26_4)) {
            return new WeightedInterpolationHandler(protocol, position, target, ticks, data.updateInterval(type));
        }
        if (protocol.isAtLeast(Release.V26_3)) {
            return new SteppedInterpolationHandler(protocol, position, target, ticks);
        }
        return new LinearInterpolationHandler(protocol, position, target, ticks);
    }
}
