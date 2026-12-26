package org.firstinspires.ftc.teamcode.sim;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.qualcomm.robotcore.hardware.Gamepad;

import org.firstinspires.ftc.teamcode.config.FieldPoses;
import org.firstinspires.ftc.teamcode.config.RobotConfig;
import org.firstinspires.ftc.teamcode.opmodes.TeleOpRed;
import org.firstinspires.ftc.teamcode.tests.Test13Turret;
import org.firstinspires.ftc.teamcode.util.Alliance;
import org.firstinspires.ftc.teamcode.util.Pose2d;
import org.firstinspires.ftc.teamcode.util.PoseStorage;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.function.Consumer;

/** The robot with the turret: is it safe, does it find its switch, and does it aim? */
public class TurretSimTest {
    private SimRobot r;
    private SimDriverStation ds;
    private Gamepad pad;

    @Before public void turretOn() { RobotConfig.HAS_TURRET = true; forget(); }

    @After public void turretOff() {
        if (ds != null) ds.stop(); // also after a failure, or it disturbs the next test
        RobotConfig.HAS_TURRET = false;
        RobotConfig.TURRET_MIDDLE_DEG = 0;
        RobotConfig.HOOD_STEEP_POSITION = RobotConfig.HOOD_FLAT_POSITION = 0.5;
        RobotConfig.FLOWER_ARM_IN = RobotConfig.FLOWER_ARM_OUT = 0.5;
        forget();
    }

    private static void forget() {
        PoseStorage.lastPose = null;
        PoseStorage.turretHomed = false;
    }

    /** Test 13 with the turret at this angle at INIT. */
    private void test13(double startsAt, Consumer<SimRobot> setUp) throws Exception {
        r = new SimRobot(Alliance.RED, new Pose2d(-48, -45, 0));
        r.openFloor = true;
        r.turretAngle = startsAt;
        setUp.accept(r);
        ds = new SimDriverStation(new Test13Turret(), r.hardware(true, true, true), true, 1);
        pad = ds.opMode.gamepad1;
        ds.init(0.5);
        assertEquals("must not move before START", startsAt, r.turretAngle, 0.01);
        ds.start();
        ds.run(0.2);
    }

    private void stop() throws Exception {
        ds.stop();
        ds = null;
        assertFalse("everything is off after STOP", r.anythingRunning());
    }

    /** Seconds until it is within a degree, and stays there. */
    private double timeTo(double degrees) throws Exception {
        double t = 0, there = 0;
        while (there < 0.3) {
            assertTrue("reaches " + degrees + ", is at " + r.turretAngle + "\n" + ds.screen(), t < 3);
            ds.run(0.02);
            t += 0.02;
            there = Math.abs(r.turretAngle - degrees) < 1 ? there + 0.02 : 0;
        }
        return t - there;
    }

    @Test public void goesWhereItIsTold() throws Exception {
        test13(0, x -> {});
        pad.dpad_left = true;
        double quarter = timeTo(90);
        pad.dpad_left = false;
        pad.dpad_right = true;
        double half = timeTo(-90);
        pad.dpad_right = false;
        pad.b = true;
        timeTo(0);
        System.out.printf("==== TURRET: 90 degrees in %.2f s, 180 degrees in %.2f s%n", quarter, half);
        stop();
    }

    @Test public void neverPassesItsLimits() throws Exception {
        test13(0, x -> {});
        for (float stick : new float[] {-1, 1}) { // left, then right
            pad.right_stick_x = stick;
            ds.run(6);
            assertEquals("goes to the limit (10 less, because it was not homed)", 160, Math.abs(r.turretAngle), 4);
        }
        pad.right_stick_x = 0;
        ds.run(1);
        assertTrue("the wires: went to " + r.mostTurretAngle, r.mostTurretAngle < 174);
        assertEquals("never runs into the bump stop", 0, r.bumps);
        stop();
    }

    @Test public void homingFixesAWrongStart() throws Exception {
        for (double start : new double[] {25, 140, -160, -176}) { // the last one starts ON the switch
            forget();
            test13(start, x -> {});
            pad.a = true;
            for (int i = 0; i < 120 && !PoseStorage.turretHomed; i++) ds.run(0.1);
            assertTrue("homed from " + start + "\n" + ds.screen(), PoseStorage.turretHomed);
            pad.a = false;
            pad.b = true;
            ds.run(2);
            assertEquals("the middle, after starting at " + start, 0, r.turretAngle, 1.5);
            assertEquals("gently", 0, r.bumps);
            stop();
        }
    }

    /** The hub remembers the angle, so TELEOP must not think that the turret is in the middle again. */
    @Test public void remembersItsAngleAfterHoming() throws Exception {
        test13(10, x -> {});
        pad.a = true;
        for (int i = 0; i < 120 && !PoseStorage.turretHomed; i++) ds.run(0.1);
        pad.a = false;
        pad.dpad_left = true;
        ds.run(1.5);
        stop();
        ds = new SimDriverStation(new Test13Turret(), r.hardware(true, true, true), true, 1);
        ds.init(0.3);
        ds.start();
        ds.opMode.gamepad1.b = true;
        ds.run(1.5);
        assertEquals(0, r.turretAngle, 1.5);
        stop();
    }

    @Test public void stopsWhenSomethingIsWrong() throws Exception {
        test13(0, x -> x.turretJammed = true);
        pad.dpad_left = true;
        ds.run(1.5);
        assertTrue(ds.screen(), ds.screen().contains("blocked"));
        assertEquals("motor off when it is blocked", 0, r.turret.command, 0);
        stop();

        forget();
        test13(0, x -> x.switchAlwaysPressed = true);
        pad.a = true;
        ds.run(4);
        assertFalse("a broken switch must not count as homed", PoseStorage.turretHomed);
        assertTrue(ds.screen(), ds.screen().contains("always pressed"));
        stop();

        forget();
        test13(0, x -> x.switchMissing = true);
        pad.a = true;
        ds.run(12);
        assertFalse(PoseStorage.turretHomed);
        assertTrue(ds.screen(), ds.screen().contains("STOPPED"));
        assertEquals(0, r.turret.command, 0);
        stop();
    }

    @Test public void keepsPointingWhileTheRobotTurns() throws Exception {
        RobotConfig.TURRET_MIDDLE_DEG = 180;
        r = new SimRobot(Alliance.RED, new Pose2d(-40, -52, -90));
        r.onBoard = 0;
        ds = new SimDriverStation(new TeleOpRed(), r.hardware(true, true, true), true, 1);
        ds.init(0.3);
        ds.start();
        ds.run(1);
        double worst = 0;
        ds.opMode.gamepad1.right_stick_x = 0.35f;
        for (int i = 0; i < 26; i++) {
            ds.run(0.05);
            double points = r.heading + Math.PI + Math.toRadians(r.turretAngle);
            double wanted = Math.atan2(-15.9 - r.y, r.hiveX - r.x);
            if (i > 8) worst = Math.max(worst, Math.abs(Math.toDegrees(Pose2d.wrap(points - wanted))));
        }
        System.out.printf("==== TURRET: at most %.1f degrees off while the robot turns %.0f degrees/s%n", worst,
                Math.abs(Math.toDegrees(r.fr.speed - r.fl.speed) / 2 * SimRobot.TOP_SPEED / SimRobot.TURN_RADIUS));
        assertTrue("was " + worst + " degrees off", worst < 6);
        stop();
    }

    @Test public void hoodAndArmOnlyMoveWhenMeasured() throws Exception {
        for (boolean measured : new boolean[] {false, true}) {
            forget();
            if (measured) {
                RobotConfig.HOOD_STEEP_POSITION = 0.2;
                RobotConfig.HOOD_FLAT_POSITION = 0.8;
                RobotConfig.FLOWER_ARM_OUT = 0.9;
            }
            r = new SimRobot(Alliance.RED, FieldPoses.Start.BY_OUR_CELL.redPose);
            ds = new SimDriverStation(new TeleOpRed(), r.hardware(true, true, true), true, 1);
            ds.init(0.3);
            assertTrue("nothing moves before START", Double.isNaN(r.servoAt[0]) && Double.isNaN(r.servoAt[1]));
            ds.start();
            ds.opMode.gamepad2.y = true;
            ds.run(0.5);
            // 60 degrees is 14/24 of the way from flat (0.8) to steep (0.2)
            assertEquals(measured ? 0.45 : Double.NaN, r.servoAt[0], 0.001);
            assertEquals(measured ? 0.9 : Double.NaN, r.servoAt[1], 0.001);
            stop();
        }
    }

    // ------------------------------------------------------------------ whole matches
    private static final int MATCHES = 10;

    private double autos(String what, Consumer<SimRobot> setUp) throws Exception {
        double points = 0, tips = 0;
        for (int i = 0; i < 2 * MATCHES; i++) {
            forget();
            Alliance alliance = i % 4 < 2 ? Alliance.RED : Alliance.BLUE;
            AutoMatch m = new AutoMatch(alliance, i % 2, true, true, i + 1, setUp).play();
            System.out.println(m.result() + String.format(", turret to %.0f", m.robot.mostTurretAngle));
            m.checkRules();
            assertTrue("the wires: went to " + m.robot.mostTurretAngle, m.robot.mostTurretAngle < 176);
            if (m.robot.turretJammed) assertTrue("the blocked turret stays put", m.robot.mostTurretAngle < 10);
            else assertTrue("it really uses the turret", m.robot.mostTurretAngle > 10);
            points += m.points;
            tips += m.robot.tips;
        }
        System.out.printf("==== %s: %.1f points, %.2f TIPS on average%n", what, points / 2 / MATCHES, tips / 2 / MATCHES);
        return points / 2 / MATCHES;
    }

    @Test public void autoMiddleAtTheFront() throws Exception { assertTrue(autos("AUTO, turret middle = front", x -> {}) > 30); }

    @Test public void autoMiddleAtTheBack() throws Exception {
        RobotConfig.TURRET_MIDDLE_DEG = 180;
        assertTrue(autos("AUTO, turret middle = back", x -> {}) > 35);
    }

    @Test public void teleOpMiddleAtTheFront() throws Exception {
        assertTrue(new TeleOpSimTest().play("TELEOP, turret middle = front", true, x -> forget()) >= 3);
    }

    @Test public void teleOpMiddleAtTheBack() throws Exception {
        RobotConfig.TURRET_MIDDLE_DEG = 180;
        assertTrue(new TeleOpSimTest().play("TELEOP, turret middle = back", true, x -> forget()) >= 4);
    }

    /** The turret motor is unplugged or blocked: the robot turns itself to aim. */
    @Test public void stillScoresWithAJammedTurret() throws Exception {
        RobotConfig.TURRET_MIDDLE_DEG = 180;
        assertTrue(autos("AUTO, turret blocked", x -> x.turretJammed = true) > 20);
    }
}
