package com.radaeli.createconveyorlift;

public final class ConveyorLiftMathTests {
    private ConveyorLiftMathTests() {
    }

    public static void main(String[] args) {
        testBeltLinearSpeed();
        testDirectionAwareSpeed();
        testPortPropagationAll16Rotations();
        testTrayPosesOnTheRuns();
        testTrayPathIsContinuous();
        testTrayAtEntryMatchesTheTrays();
        testPhaseDifference();
        testCargoSitsOnItsTray();
        testCurtain();
        testPaceMeetsTheBelt();
        testPaceStaysWithinTheSpeedOfTheLift();
        testValidateSpan();
        testConfigClamping();
        System.out.println("ConveyorLiftMathTests: ALL 13 TEST GROUPS PASSED");
    }

    private static void testBeltLinearSpeed() {
        assertNear(0.0f, ConveyorLiftMath.beltLinearSpeed(0.0f), 1e-6f, "0 RPM");
        assertNear(16.0f / 480.0f, ConveyorLiftMath.beltLinearSpeed(16.0f), 1e-6f, "16 RPM");
        assertNear(256.0f / 480.0f, ConveyorLiftMath.beltLinearSpeed(256.0f), 1e-6f, "256 RPM");
        assertNear(-64.0f / 480.0f, ConveyorLiftMath.beltLinearSpeed(-64.0f), 1e-6f, "-64 RPM");
    }

    private static void testDirectionAwareSpeed() {
        // Shaft RPM of a horizontal belt feeding each outward-facing bottom port.
        float[] incoming = {-64, -64, 64, 64}; // SOUTH, WEST, NORTH, EAST
        for (int facing = 0; facing < incoming.length; facing++) {
            assertNear(64f / 480f, ConveyorLiftMath.directionAwareLiftSpeed(incoming[facing], facing),
                    1e-6f, "Incoming belt lifts at facing " + facing);
            assertNear(-64f / 480f, ConveyorLiftMath.directionAwareLiftSpeed(-incoming[facing], facing),
                    1e-6f, "Outgoing belt lowers at facing " + facing);
        }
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
                // Speed of a Belt on the shaft of the top port, along the facing of that port
                float outgoing = ConveyorLiftMath.beltLinearSpeed(topRpm) * ConveyorLiftMath.shaftDirectionSign(t);
                assertNear(bottomLinear, outgoing, 1e-6f, "Cargo that goes up leaves on the Belt of the top for b=" + b + ", t=" + t);
            }
        }
        // Cargo keeps its direction between opposite facings, so both shafts turn the same way
        assertNear(1.0f, ConveyorLiftMath.portPropagationModifier(0, 2), 1e-6f, "SOUTH vs NORTH");
        assertNear(1.0f, ConveyorLiftMath.portPropagationModifier(1, 3), 1e-6f, "WEST vs EAST");
        // It comes back between equal facings
        for (int f = 0; f < 4; f++) {
            assertNear(-1.0f, ConveyorLiftMath.portPropagationModifier(f, f), 1e-6f, "Same facing " + f);
        }
    }

    private static void testTrayPosesOnTheRuns() {
        for (int height : new int[]{2, 3, 6, 32}) {
            float travel = ConveyorLiftCircuit.travel(height);
            float loop = ConveyorLiftCircuit.trayCount(height);
            for (float d = 0.0f; d <= travel; d += 0.05f) {
                ConveyorLiftCircuit.TrayPose pose = ConveyorLiftCircuit.trayPose(d, height);
                assertNear(0.0f, pose.angle(), 1e-4f, "Open in front at " + d);
                assertNear(ConveyorLiftCircuit.FRONT_Z, pose.z(), 1e-4f, "In front at " + d);
                assertNear(ConveyorLiftCircuit.PORT_HINGE + d, pose.y(), 1e-4f, "Trays are one block apart in front");
            }
            int behind = 0;
            for (float d = 0.0f; d < loop; d += 0.05f) {
                ConveyorLiftCircuit.TrayPose pose = ConveyorLiftCircuit.trayPose(d, height);
                boolean betweenPorts = pose.y() > ConveyorLiftCircuit.PORT_HINGE + 0.01f
                        && pose.y() < ConveyorLiftCircuit.PORT_HINGE + travel - 0.01f;
                if (betweenPorts && pose.z() > ConveyorLiftCircuit.BACK_Z - 1e-4f) {
                    assertNear(90.0f, pose.angle(), 1e-3f, "Folded behind at " + d);
                    behind++;
                }
            }
            assertTrue(behind > 0, "Trays return behind the tracks");
        }
    }

    private static void testTrayPathIsContinuous() {
        float step = 0.002f;
        for (int height : new int[]{2, 5}) {
            float loop = ConveyorLiftCircuit.trayCount(height);
            ConveyorLiftCircuit.TrayPose last = ConveyorLiftCircuit.trayPose(0.0f, height);
            for (float d = step; d <= loop + step; d += step) {
                ConveyorLiftCircuit.TrayPose pose = ConveyorLiftCircuit.trayPose(d, height);
                float moved = (float) Math.hypot(pose.y() - last.y(), pose.z() - last.z());
                assertTrue(moved < step * 1.1f + 1e-4f, "Hinge jumps at " + d + " by " + moved);
                assertTrue(Math.abs(pose.angle() - last.angle()) < 1.0f, "Tray snaps at " + d);
                last = pose;
            }
        }
    }

    private static void testTrayAtEntryMatchesTheTrays() {
        int height = 4;
        for (float step : new float[]{0.03f, -0.03f, 0.533f, -0.533f}) {
            boolean up = step > 0.0f;
            float phase = 0.0f;
            int boarded = 0;
            int ticks = 400;
            for (int i = 0; i < ticks; i++) {
                phase = ConveyorLiftCircuit.wrapPhase(phase + step);
                float tray = ConveyorLiftCircuit.trayAtEntry(phase, step, height);
                if (Float.isNaN(tray)) {
                    continue;
                }
                boarded++;
                float entry = ConveyorLiftCircuit.portPosition(up, height);
                float past = up ? tray - entry : entry - tray;
                assertTrue(past >= 0.0f && past < Math.abs(step), "Boards within the step, past=" + past);
                float offTray = ConveyorLiftCircuit.phaseDifference(phase, tray - 0.5f);
                assertNear(0.0f, offTray, 1e-3f, "Boards exactly on a tray");
            }
            assertNear(ticks * Math.abs(step), boarded, 1.01f, "Every tray stops by once, step " + step);
        }
        assertTrue(Float.isNaN(ConveyorLiftCircuit.trayAtEntry(0.0f, 0.0f, height)), "Nothing boards a stopped lift");
    }

    private static void testPhaseDifference() {
        assertNear(0.1f, ConveyorLiftCircuit.phaseDifference(0.2f, 0.3f), 1e-5f, "Forward");
        assertNear(-0.1f, ConveyorLiftCircuit.phaseDifference(0.3f, 0.2f), 1e-5f, "Backward");
        assertNear(0.1f, ConveyorLiftCircuit.phaseDifference(0.95f, 0.05f), 1e-5f, "Across the wrap");
    }

    private static void testCargoSitsOnItsTray() {
        int height = 5;
        for (float d = 0.0f; d <= ConveyorLiftCircuit.travel(height); d += 0.1f) {
            float surface = ConveyorLiftCircuit.trayPose(d, height).y() + ConveyorLiftCircuit.SURFACE;
            assertNear(surface, ConveyorLiftCircuit.cargoSurface(0.5f + d), 1e-5f, "Cargo touches the tray at " + d);
        }
        assertNear(13.0f / 16.0f, ConveyorLiftCircuit.cargoSurface(0.5f), 1e-6f, "Bottom mouth is level with a belt");
        assertNear(1.0f, ConveyorLiftCircuit.mouthSlide(0.5f, height), 1e-6f, "Stands in the bottom mouth");
        assertNear(1.0f, ConveyorLiftCircuit.mouthSlide(4.5f, height), 1e-6f, "Stands in the top mouth");
        assertNear(0.0f, ConveyorLiftCircuit.mouthSlide(2.5f, height), 1e-6f, "Sits on the tray in between");
    }

    private static void testCurtain() {
        LiftCurtain server = new LiftCurtain();
        LiftCurtain client = new LiftCurtain();
        client.restore(server.pushes());
        assertTrue(!client.follow(server.pushes()), "Nothing happened yet");

        server.push(true);
        assertTrue(client.follow(server.pushes()), "Push reaches the client");
        assertNear(-1.0f, client.swing(1.0f), 1e-6f, "Pushed in");
        assertTrue(!client.follow(server.pushes()), "Same push only once");
        server.push(true);
        assertTrue(client.follow(server.pushes()), "Second push in the same direction still counts");
        server.push(false);
        client.follow(server.pushes());
        assertNear(1.0f, client.swing(1.0f), 1e-6f, "Pushed out");

        for (int i = 0; i < 400; i++) {
            client.tick(40.0f);
        }
        assertNear(0.0f, client.swing(1.0f), 0.0f, "Comes to rest");
        assertNear(40.0f, client.lift(1.0f), 0.0f, "Rests on the cargo");

        assertNear(0.0f, ConveyorLiftCircuit.flapRestAngle(0.0f), 1e-6f, "Flat items pass below");
        assertTrue(ConveyorLiftCircuit.flapRestAngle(4.0f) < ConveyorLiftCircuit.flapRestAngle(9.0f), "Taller cargo lifts it more");
    }

    /** A belt that brings an item every {@code gap} blocks to a lift of the same speed. */
    private static void testPaceMeetsTheBelt() {
        for (float rpm : new float[]{8.0f, 16.0f, 33.0f, 64.0f, 128.0f}) {
            float speed = ConveyorLiftMath.beltLinearSpeed(rpm);
            for (float gap : new float[]{1.0f, 1.25f, 1.5f, 2.0f, 3.25f}) {
                for (float start = 0.0f; start < 1.0f; start += 0.125f) {
                    float phase = start;
                    float owed = 0.0f;
                    float left = 0.5f;
                    int waited = 0;
                    for (int item = 0; item < 30; ) {
                        left = Math.max(0.0f, left - speed);
                        float ticks = left > 0.0f ? (float) Math.ceil(left / speed + 0.01f) : 0.0f;
                        float tray = 1.0f - ConveyorLiftCircuit.pastEntry(phase, true);
                        float step = speed * ConveyorLiftCircuit.pace(tray, ticks, speed, owed);
                        owed = Math.max(0.0f, owed - speed);
                        phase = ConveyorLiftCircuit.wrapPhase(phase + step);
                        if (left > 0.0f) {
                            continue;
                        }
                        if (Float.isNaN(ConveyorLiftCircuit.trayAtEntry(phase, step, 4))) {
                            waited++;
                            continue;
                        }
                        assertTrue(item < 5 || waited <= 2, "Item " + item + " waited " + waited + " ticks at "
                                + rpm + " RPM, one every " + gap + " blocks, start " + start);
                        owed++;
                        left = Math.max(speed, gap - waited * speed);
                        waited = 0;
                        item++;
                    }
                }
            }
        }
    }

    private static void testPaceStaysWithinTheSpeedOfTheLift() {
        float speed = ConveyorLiftMath.beltLinearSpeed(16.0f);
        float fast = 1.0f + ConveyorLiftCircuit.PACE_RANGE;
        float slow = 1.0f - ConveyorLiftCircuit.PACE_RANGE;
        assertNear(1.0f, ConveyorLiftCircuit.pace(0.4f, Float.POSITIVE_INFINITY, speed, 0.0f), 1e-6f, "Normal pace with nothing coming");
        assertNear(fast, ConveyorLiftCircuit.pace(0.4f, 0.0f, speed, 0.0f), 1e-6f, "Hurries to waiting cargo");
        for (float tray = 0.01f; tray <= 1.0f; tray += 0.03f) {
            for (int ticks = 0; ticks < 400; ticks++) {
                float pace = ConveyorLiftCircuit.pace(tray, ticks, speed, 0.0f);
                assertTrue(pace >= slow - 1e-5f && pace <= fast + 1e-5f, "Within range, got " + pace);
            }
        }

        // Cargo that never stops coming gains one tray at most.
        float phase = 0.0f;
        float owed = 0.0f;
        int boarded = 0;
        int ticks = 3000;
        for (int i = 0; i < ticks; i++) {
            float step = speed * ConveyorLiftCircuit.pace(1.0f - ConveyorLiftCircuit.pastEntry(phase, true), 0.0f, speed, owed);
            owed = Math.max(0.0f, owed - speed);
            phase = ConveyorLiftCircuit.wrapPhase(phase + step);
            if (!Float.isNaN(ConveyorLiftCircuit.trayAtEntry(phase, step, 4))) {
                boarded++;
                owed++;
            }
        }
        assertTrue(boarded >= ticks * speed - 1 && boarded <= ticks * speed + 2, "Carries what its speed allows, took " + boarded);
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
