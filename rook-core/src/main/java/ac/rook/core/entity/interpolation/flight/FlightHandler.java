/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.flight;

import ac.rook.core.entity.interpolation.handler.InterpolationHandler;
import ac.rook.core.entity.interpolation.handler.NoOpInterpolationHandler;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.PossiblePosition;

import java.util.List;

// AbstractHurtingProjectile.tick on a client. An update places it, and it flies on from there
public final class FlightHandler implements InterpolationHandler {

    private static final double MIN_LENGTH = 1.0E-5F; // Vec3.normalize
    private static final double FLUID_PUSH = 0.014; // EntityFluidInteraction, water

    private enum Course {
        NOT_ADDED,
        KNOWN,
        LOST
    }

    private final Flight flight;
    private final NoOpInterpolationHandler placed;
    private final CulledPath culledPath = new CulledPath();
    private Course course;
    private double motionX;
    private double motionY;
    private double motionZ;
    private double power;
    private double speed;

    private FlightHandler(Flight flight, NoOpInterpolationHandler placed, Course course) {
        this.flight = flight;
        this.placed = placed;
        this.course = course;
        this.power = flight.firstPower();
        this.speed = flight.maxSpeed();
    }

    public static FlightHandler notAdded(Flight flight, PossiblePosition position) {
        return new FlightHandler(flight, new NoOpInterpolationHandler(position), Course.NOT_ADDED);
    }

    public static FlightHandler lost(Flight flight, PossiblePosition position) {
        return new FlightHandler(flight, new NoOpInterpolationHandler(position), Course.LOST);
    }

    @Override
    public boolean interpolateTo(EntityUpdate update) {
        if (update instanceof EntityUpdate.Teleport || placed.restartsOn(update)) {
            culledPath.placed();
        }
        switch (update) {
            case EntityUpdate.Motion motion -> setMotion(motion);
            case EntityUpdate.Power sent -> power = sent.acceleration();
            case EntityUpdate.Teleport _ -> {
                placed.interpolateTo(update);
                loseCourse(); // ClientPacketListener.setValuesFromPositionPacket sets its motion too
            }
            default -> placed.interpolateTo(update);
        }
        return true;
    }

    private void setMotion(EntityUpdate.Motion motion) {
        if (motion.added() && course != Course.KNOWN) {
            speed += length(motion.x(), motion.y(), motion.z());
            flight.updateMaxSpeed(speed);
            return;
        }
        motionX = motion.x() + (motion.added() ? motionX : 0.0);
        motionY = motion.y() + (motion.added() ? motionY : 0.0);
        motionZ = motion.z() + (motion.added() ? motionZ : 0.0);
        course = Course.KNOWN;
        updateSpeed(length(motionX, motionY, motionZ));
    }

    private void updateSpeed(double speed) {
        this.speed = speed;
        flight.updateMaxSpeed(speed);
    }

    private void loseCourse() {
        if (course == Course.KNOWN) {
            course = Course.LOST;
        }
    }

    @Override
    public void interpolate() {
        switch (course) {
            case NOT_ADDED -> {}
            case KNOWN -> fly();
            case LOST -> drift();
        }
        if (course != Course.NOT_ADDED) {
            flight.moved(placed.position());
        }
    }

    private void fly() {
        applyInertia();
        PossiblePosition from = placed.position();
        if (!flight.isFree(from, motionX, motionY, motionZ)) {
            loseCourse();
            from.inflate(speed);
            return;
        }
        from.set(
                from.minX() + motionX,
                from.minY() + motionY,
                from.minZ() + motionZ,
                from.maxX() + motionX,
                from.maxY() + motionY,
                from.maxZ() + motionZ);
        if (flight.windCharge()) {
            culledPath.flown(motionX, motionY, motionZ);
        }
    }

    private void applyInertia() {
        double length = length(motionX, motionY, motionZ);
        double added = length < MIN_LENGTH ? 0.0 : power;
        double divisor = length < MIN_LENGTH ? 1.0 : length;
        motionX = (motionX + motionX / divisor * added) * flight.inertia();
        motionY = (motionY + motionY / divisor * added) * flight.inertia();
        motionZ = (motionZ + motionZ / divisor * added) * flight.inertia();
        updateSpeed(length(motionX, motionY, motionZ));
    }

    private void drift() {
        updateSpeed((speed + Math.abs(power)) * flight.inertia() + FLUID_PUSH);
        placed.position().inflate(speed);
    }

    @Override
    public void rotated() {
        loseCourse();
        speed = Math.max(speed, flight.maxSpeed());
    }

    @Override
    public boolean hasActiveInterpolation() {
        return course != Course.NOT_ADDED;
    }

    @Override
    public CulledPath culledPath() {
        return culledPath;
    }

    @Override
    public PossiblePosition position() {
        return placed.position();
    }

    @Override
    public void bounds(PossiblePosition into) {
        placed.bounds(into);
    }

    @Override
    public boolean sameState(InterpolationHandler other) {
        return other instanceof FlightHandler flown
                && flown.course == course
                && Double.compare(flown.power, power) == 0
                && Double.compare(flown.speed, speed) == 0
                && (course != Course.KNOWN || sameMotion(flown));
    }

    private boolean sameMotion(FlightHandler other) {
        return Double.compare(other.motionX, motionX) == 0
                && Double.compare(other.motionY, motionY) == 0
                && Double.compare(other.motionZ, motionZ) == 0;
    }

    @Override
    public void includePosition(InterpolationHandler other) {
        placed.includePosition(other);
        culledPath.include(other.culledPath());
    }

    @Override
    public long endsBy(long tick, long lastUpdateTick, List<EntityUpdate> updates) {
        return Long.MAX_VALUE;
    }

    @Override
    public boolean endAfter(EntityUpdate update, boolean endKnown, PossiblePosition end, PossiblePosition bounds) {
        return placed.endAfter(update, endKnown, end, bounds);
    }

    @Override
    public boolean restartsOn(EntityUpdate update) {
        return placed.restartsOn(update);
    }

    @Override
    public void endAt(PossiblePosition end) {
        placed.endAt(end);
        culledPath.placed();
    }

    @Override
    public InterpolationHandler copy() {
        FlightHandler copy = new FlightHandler(flight, new NoOpInterpolationHandler(placed.position()), course);
        copy.culledPath.include(culledPath);
        copy.motionX = motionX;
        copy.motionY = motionY;
        copy.motionZ = motionZ;
        copy.power = power;
        copy.speed = speed;
        return copy;
    }

    private static double length(double x, double y, double z) {
        return Math.sqrt(x * x + y * y + z * z);
    }
}
