package com.radaeli.createconveyorlift;

public final class ConveyorLiftMathTests {
    private ConveyorLiftMathTests() {
    }

    public static void main(String[] args) {
        testBeltLinearSpeed();
        testDirectionAwareSpeed();
        testPortPropagationAll16Rotations();
        testShelfFoldAngleCurve();
        testWrappedShelfPosition();
        testValidateSpan();
        testClearanceAndBackpressure();
        testConfigClamping();
        System.out.println("ConveyorLiftMathTests: ALL 8 TEST GROUPS PASSED");
    }

    private static void testBeltLinearSpeed() {
        assertNear(0.0f, ConveyorLiftMath.beltLinearSpeed(0.0f), 1e-6f, "0 RPM");
        assertNear(16.0f / 480.0f, ConveyorLiftMath.beltLinearSpeed(16.0f), 1e-6f, "16 RPM");
        assertNear(256.0f / 480.0f, ConveyorLiftMath.beltLinearSpeed(256.0f), 1e-6f, "256 RPM");
        assertNear(-64.0f / 480.0f, ConveyorLiftMath.beltLinearSpeed(-64.0f), 1e-6f, "-64 RPM");
    }

    private static void testDirectionAwareSpeed() {
        // 0=SOUTH (+1), 1=WEST (+1), 2=NORTH (-1), 3=EAST (-1)
        assertTrue(ConveyorLiftMath.directionAwareLiftSpeed(64.0f, 0) > 0.0f, "SOUTH +64 -> UP");
        assertTrue(ConveyorLiftMath.directionAwareLiftSpeed(64.0f, 1) > 0.0f, "WEST +64 -> UP");
        assertTrue(ConveyorLiftMath.directionAwareLiftSpeed(64.0f, 2) < 0.0f, "NORTH +64 -> DOWN");
        assertTrue(ConveyorLiftMath.directionAwareLiftSpeed(64.0f, 3) < 0.0f, "EAST +64 -> DOWN");
        assertTrue(ConveyorLiftMath.directionAwareLiftSpeed(-64.0f, 2) > 0.0f, "NORTH -64 -> UP");
    }

    private static void testPortPropagationAll16Rotations() {
        for (int b = 0; b < 4; b++) {
            for (int t = 0; t < 4; t++) {
                float modBT = ConveyorLiftMath.portPropagationModifier(b, t);
                float modTB = ConveyorLiftMath.portPropagationModifier(t, b);
                assertTrue(modBT == 1.0f || modBT == -1.0f, "Modifier must be +/-1");
                assertNear(modBT, modTB, 1e-6f, "Modifier must be symmetric");

                float bottomRpm = 64.0f;
                float topRpm = bottomRpm * modBT;
                float bottomLinear = ConveyorLiftMath.directionAwareLiftSpeed(bottomRpm, b);
                float topLinear = ConveyorLiftMath.directionAwareLiftSpeed(topRpm, t);
                assertNear(bottomLinear, topLinear, 1e-6f, "Direction-aware speed invariant for b=" + b + ", t=" + t);
            }
        }
        // Opposite facings (0 vs 2, 1 vs 3) must invert sign (-1.0f)
        assertNear(-1.0f, ConveyorLiftMath.portPropagationModifier(0, 2), 1e-6f, "SOUTH vs NORTH");
        assertNear(-1.0f, ConveyorLiftMath.portPropagationModifier(1, 3), 1e-6f, "WEST vs EAST");
        // Same facing must keep sign (+1.0f)
        for (int f = 0; f < 4; f++) {
            assertNear(1.0f, ConveyorLiftMath.portPropagationModifier(f, f), 1e-6f, "Same facing " + f);
        }
    }

    private static void testShelfFoldAngleCurve() {
        int height = 6;
        assertNear(-90.0f, ConveyorLiftMath.shelfFoldAngleDegrees(0.0f, height), 1e-4f, "Bottom folded");
        assertNear(-90.0f, ConveyorLiftMath.shelfFoldAngleDegrees(0.15f, height), 1e-4f, "Bottom fold margin");
        float midUnfold = ConveyorLiftMath.shelfFoldAngleDegrees(0.35f, height);
        assertNear(-45.0f, midUnfold, 1e-3f, "Mid bottom unfold");
        assertNear(0.0f, ConveyorLiftMath.shelfFoldAngleDegrees(0.55f, height), 1e-4f, "Deployed after bottom");
        assertNear(0.0f, ConveyorLiftMath.shelfFoldAngleDegrees(3.0f, height), 1e-4f, "Flat middle");
        assertNear(0.0f, ConveyorLiftMath.shelfFoldAngleDegrees(height - 0.55f, height), 1e-4f, "Deployed before top");
        float midFold = ConveyorLiftMath.shelfFoldAngleDegrees(height - 0.35f, height);
        assertNear(45.0f, midFold, 1e-3f, "Mid top fold");
        assertNear(90.0f, ConveyorLiftMath.shelfFoldAngleDegrees(height - 0.15f, height), 1e-4f, "Top fold margin");
        assertNear(90.0f, ConveyorLiftMath.shelfFoldAngleDegrees((float) height, height), 1e-4f, "Top folded");
    }

    private static void testWrappedShelfPosition() {
        for (float scroll : new float[]{-100.25f, -3.7f, 0.0f, 1.3f, 250.9f}) {
            for (int i = 0; i < 8; i++) {
                float pos = ConveyorLiftMath.wrappedShelfPosition(i, 1.0f, scroll, 8);
                assertTrue(pos >= 0.0f && pos < 8.0f, "Wrapped pos in [0, 8): " + pos);
            }
        }
    }

    private static void testValidateSpan() {
        ConveyorLiftMath.ColumnSpan up = ConveyorLiftMath.validateSpan(10, 64, -5, 10, 69, -5, 32);
        assertTrue(up.valid(), "Upward span valid");
        assertTrue(up.placedUpward(), "Placed upward");
        assertEquals(64, up.bottomY(), "bottomY");
        assertEquals(69, up.topY(), "topY");
        assertEquals(6, up.height(), "height");

        ConveyorLiftMath.ColumnSpan down = ConveyorLiftMath.validateSpan(10, 70, -5, 10, 68, -5, 32);
        assertTrue(down.valid(), "Downward span valid");
        assertTrue(!down.placedUpward(), "Placed downward");
        assertEquals(68, down.bottomY(), "down bottomY");
        assertEquals(70, down.topY(), "down topY");
        assertEquals(3, down.height(), "down height");

        ConveyorLiftMath.ColumnSpan nonVertical = ConveyorLiftMath.validateSpan(0, 64, 0, 1, 68, 0, 32);
        assertTrue(!nonVertical.valid(), "Non-vertical rejected");

        ConveyorLiftMath.ColumnSpan tooShort = ConveyorLiftMath.validateSpan(0, 64, 0, 0, 64, 0, 32);
        assertTrue(!tooShort.valid(), "Height 1 rejected");

        ConveyorLiftMath.ColumnSpan tooTall = ConveyorLiftMath.validateSpan(0, 0, 0, 0, 32, 0, 32);
        assertTrue(!tooTall.valid(), "Height 33 rejected when max=32");

        ConveyorLiftMath.ColumnSpan exactMax = ConveyorLiftMath.validateSpan(0, 0, 0, 0, 31, 0, 32);
        assertTrue(exactMax.valid() && exactMax.height() == 32, "Exact max 32 accepted");
    }

    private static void testClearanceAndBackpressure() {
        assertTrue(ConveyorLiftMath.hasClearance(new float[]{1.5f, 2.5f}, 0.5f, 0.75f), "Clear at 0.5");
        assertTrue(!ConveyorLiftMath.hasClearance(new float[]{1.0f, 2.5f}, 0.5f, 0.75f), "Blocked at 0.5");

        float clampedUp = ConveyorLiftMath.clampAdvance(2.0f, 0.5f, 2.8f, true, 0.75f);
        assertNear(2.05f, clampedUp, 1e-5f, "Backpressure clamps upward advance");

        float clampedDown = ConveyorLiftMath.clampAdvance(2.0f, -0.5f, 1.2f, false, 0.75f);
        assertNear(1.95f, clampedDown, 1e-5f, "Backpressure clamps downward advance");
    }

    private static void testConfigClamping() {
        ConveyorLiftConfigValues.apply(1, -5.0);
        assertEquals(ConveyorLiftConfigValues.MIN_HEIGHT, ConveyorLiftConfigValues.maxHeight(), "Clamped min height");
        assertNear(0.0f, (float) ConveyorLiftConfigValues.stressImpact(), 1e-6f, "Clamped min stress");

        ConveyorLiftConfigValues.apply(999, 2.5);
        assertEquals(ConveyorLiftConfigValues.MAX_CONFIGURABLE_HEIGHT, ConveyorLiftConfigValues.maxHeight(), "Clamped max height");
        assertNear(2.5f, (float) ConveyorLiftConfigValues.stressImpact(), 1e-6f, "Valid stress");

        ConveyorLiftConfigValues.resetDefaults();
        assertEquals(ConveyorLiftConfigValues.DEFAULT_MAX_HEIGHT, ConveyorLiftConfigValues.maxHeight(), "Reset default height");
        assertNear(0.0f, (float) ConveyorLiftConfigValues.stressImpact(), 1e-6f, "Reset default stress");
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("Assertion failed: " + msg);
        }
    }

    private static void assertEquals(int expected, int actual, String msg) {
        if (expected != actual) {
            throw new AssertionError(msg + " — expected " + expected + " but got " + actual);
        }
    }

    private static void assertNear(float expected, float actual, float eps, String msg) {
        if (Math.abs(expected - actual) > eps) {
            throw new AssertionError(msg + " — expected " + expected + " +/- " + eps + " but got " + actual);
        }
    }
}
