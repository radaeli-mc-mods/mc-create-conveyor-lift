package com.radaeli.createconveyorlift;

/**
 * Pure Java domain math shared across NeoForge 1.21.1, Forge 1.20.1, and Fabric 1.20.1.
 */
public final class ConveyorLiftMath {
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
        // The bottom port faces outward, so an incoming belt travels opposite its facing.
        return -beltLinearSpeed(controllerRpm) * shaftDirectionSign(bottomFacing2dIndex);
    }

    /**
     * Rotation propagation multiplier between bottom port and top port, for any of the 16 pairs of facings.
     * Both ports face outward. While one takes cargo in, against its facing, the other sends it out, along its facing:
     *   bottomRpm * shaftDirectionSign(bottom) == -topRpm * shaftDirectionSign(top)
     * So the shafts turn the same way if the cargo keeps its direction, like the two pulleys of a Belt.
     */
    public static float portPropagationModifier(int bottomFacing2dIndex, int topFacing2dIndex) {
        return (float) (-shaftDirectionSign(bottomFacing2dIndex) * shaftDirectionSign(topFacing2dIndex));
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
