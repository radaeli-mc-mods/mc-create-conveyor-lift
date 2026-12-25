package com.radaeli.createconveyorlift;

/**
 * Pure Java domain math shared across NeoForge 1.21.1, Forge 1.20.1, and Fabric 1.20.1.
 */
public final class ConveyorLiftMath {
    private static final float FOLD_START_MARGIN = 0.15f;
    private static final float FOLD_END_MARGIN = 0.55f;

    private ConveyorLiftMath() {
    }

    /**
     * Linear travel speed in blocks per tick, matching Create's BeltInventory (speed / 480).
     */
    public static float beltLinearSpeed(float rpm) {
        return rpm / ConveyorLiftConfigValues.BELT_SPEED_DIVISOR;
    }

    /**
     * Sign convention matching Create's BeltBlockEntity#getDirectionAwareBeltMovementSpeed():
     * NORTH (-Z) -> -1, SOUTH (+Z) -> +1, EAST (+X) -> -1, WEST (-X) -> +1.
     */
    public static int shaftDirectionSign(int horizontal2dIndex) {
        // Horizontal 2D indices: 0 = SOUTH, 1 = WEST, 2 = NORTH, 3 = EAST (matches Minecraft Direction.get2DDataValue)
        return switch (Math.floorMod(horizontal2dIndex, 4)) {
            case 0, 1 -> 1;   // SOUTH (+Z), WEST (-X -> inverted to +1)
            case 2, 3 -> -1;  // NORTH (-Z), EAST (+X -> inverted to -1)
            default -> 1;
        };
    }

    /**
     * Signed linear lift speed (> 0 moves items UP from bottom to top, < 0 moves DOWN from top to bottom).
     */
    public static float directionAwareLiftSpeed(float controllerRpm, int bottomFacing2dIndex) {
        return beltLinearSpeed(controllerRpm) * shaftDirectionSign(bottomFacing2dIndex);
    }

    /**
     * Rotation propagation multiplier between bottom port and top port so that:
     *   bottomRpm * shaftDirectionSign(bottom) == topRpm * shaftDirectionSign(top)
     * regardless of independent 0/90/180/270 degree rotation.
     */
    public static float portPropagationModifier(int bottomFacing2dIndex, int topFacing2dIndex) {
        return (float) (shaftDirectionSign(bottomFacing2dIndex) * shaftDirectionSign(topFacing2dIndex));
    }

    /**
     * Computes the folding shelf pitch angle in degrees for a shelf at vertical position {@code yPos}
     * in a lift of total block height {@code height}.
     * <ul>
     *   <li>{@code 0.0f}: horizontal deployed shelf carrying items/packages</li>
     *   <li>{@code -90.0f}: folded down against the rear track inside the bottom hood</li>
     *   <li>{@code +90.0f}: folded up against the rear track inside the top hood</li>
     * </ul>
     */
    public static float shelfFoldAngleDegrees(float yPos, int height) {
        if (height < ConveyorLiftConfigValues.MIN_HEIGHT) {
            return 0.0f;
        }
        float bottomBlend = smoothStep(FOLD_START_MARGIN, FOLD_END_MARGIN, yPos);
        if (bottomBlend < 1.0f) {
            return -90.0f * (1.0f - bottomBlend);
        }
        float topStart = height - FOLD_END_MARGIN;
        float topEnd = height - FOLD_START_MARGIN;
        float topBlend = smoothStep(topStart, topEnd, yPos);
        if (topBlend > 0.0f) {
            return 90.0f * topBlend;
        }
        return 0.0f;
    }

    /**
     * Computes the wrapped vertical position of shelf {@code shelfIndex} in [0, height)
     * given a continuous {@code scrollDistance} in blocks.
     */
    public static float wrappedShelfPosition(int shelfIndex, float shelfSpacing, float scrollDistance, int height) {
        float span = Math.max((float) ConveyorLiftConfigValues.MIN_HEIGHT, (float) height);
        float raw = shelfIndex * shelfSpacing + scrollDistance;
        float mod = raw % span;
        return mod < 0.0f ? mod + span : mod;
    }

    /**
     * Checks whether a new item can be inserted at {@code entryPosition} without violating
     * {@code minSpacing} against existing items.
     */
    public static boolean hasClearance(float[] existingPositions, float entryPosition, float minSpacing) {
        for (float existing : existingPositions) {
            if (Math.abs(existing - entryPosition) < minSpacing) {
                return false;
            }
        }
        return true;
    }

    /**
     * Computes the maximum distance an item at {@code currentPos} can advance during a tick
     * without passing a blocking item ahead or crossing the exit threshold.
     */
    public static float clampAdvance(float currentPos, float delta, float blockingAheadPos, boolean movingUp, float minSpacing) {
        float target = currentPos + delta;
        if (movingUp) {
            if (blockingAheadPos > currentPos) {
                float maxAllowed = blockingAheadPos - minSpacing;
                return Math.max(currentPos, Math.min(target, maxAllowed));
            }
            return target;
        } else {
            if (blockingAheadPos < currentPos) {
                float minAllowed = blockingAheadPos + minSpacing;
                return Math.min(currentPos, Math.max(target, minAllowed));
            }
            return target;
        }
    }

    /**
     * Validates a two-click vertical placement between start and end coordinates.
     */
    public static ColumnSpan validateSpan(int x1, int y1, int z1, int x2, int y2, int z2, int maxHeight) {
        if (x1 != x2 || z1 != z2) {
            return ColumnSpan.invalid("create_conveyor_lift.placement.not_vertical");
        }
        int bottomY = Math.min(y1, y2);
        int topY = Math.max(y1, y2);
        int height = topY - bottomY + 1;
        if (height < ConveyorLiftConfigValues.MIN_HEIGHT) {
            return ColumnSpan.invalid("create_conveyor_lift.placement.too_short");
        }
        if (height > maxHeight) {
            return ColumnSpan.invalid("create_conveyor_lift.placement.too_tall");
        }
        return new ColumnSpan(true, x1, bottomY, topY, z1, height, y2 >= y1, null);
    }

    private static float smoothStep(float edge0, float edge1, float x) {
        if (edge1 <= edge0) {
            return x < edge0 ? 0.0f : 1.0f;
        }
        float t = Math.max(0.0f, Math.min(1.0f, (x - edge0) / (edge1 - edge0)));
        return t * t * (3.0f - 2.0f * t);
    }

    public record ColumnSpan(
            boolean valid,
            int x,
            int bottomY,
            int topY,
            int z,
            int height,
            boolean placedUpward,
            String errorKey
    ) {
        public static ColumnSpan invalid(String errorKey) {
            return new ColumnSpan(false, 0, 0, 0, 0, 0, true, errorKey);
        }
    }
}
