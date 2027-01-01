/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.level;

import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.world.state.GameEvent;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionTypeDefinition;

public final class WeatherTracker implements LevelListener {

    private static final float STARTS_AT = 0.0F; // ClientPacketListener.handleGameEvent, START_RAINING
    private static final float STOPS_AT = 1.0F; // ClientPacketListener.handleGameEvent, STOP_RAINING

    private final Weather weather;
    private final ClientLevel level;
    private final boolean noEndWeather;
    private float newestRainLevel;
    private boolean newestCanHaveWeather = true;

    public WeatherTracker(Weather weather, ClientLevel level, Protocol protocol) {
        this.weather = weather;
        this.level = level;
        this.noEndWeather = protocol.isAtLeast(Release.V1_21_11);
    }

    public void gameEvent(GameEvent packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        GameEvent.Type event = packet.event();
        if (GameEvent.Type.START_RAINING.equals(event)) {
            setRainLevel(STARTS_AT);
        } else if (GameEvent.Type.STOP_RAINING.equals(event)) {
            setRainLevel(STOPS_AT);
        } else if (GameEvent.Type.RAIN_LEVEL_CHANGE.equals(event)) {
            setRainLevel(Math.clamp(packet.parameter(), 0.0F, 1.0F));
        }
    }

    @Override
    public void newLevel() {
        setRainLevel(0.0F);
        boolean canHaveWeather = canHaveWeather();
        if (canHaveWeather != newestCanHaveWeather) {
            newestCanHaveWeather = canHaveWeather;
            weather.canHaveWeather().set(canHaveWeather);
        }
    }

    private boolean canHaveWeather() {
        DimensionTypeDefinition type = level.dimensionType();
        boolean sky = type == null || type.hasSkyLight() && !type.hasCeiling();
        return sky && !(noEndWeather && Dimension.THE_END.equals(level.dimension()));
    }

    private void setRainLevel(float rainLevel) {
        if (Float.compare(rainLevel, newestRainLevel) != 0) {
            newestRainLevel = rainLevel;
            weather.rainLevel().set(rainLevel);
        }
    }
}
