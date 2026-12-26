package org.firstinspires.ftc.teamcode.tests;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.config.RobotConfig;
import org.firstinspires.ftc.teamcode.util.Pose2d;

/**
 * Everything the turret can do, one button at a time. Robot on a box, hands and wires away from the gears.
 * Before INIT: point the turret at its middle mark by hand.
 *
 *   right stick left / right   turn it by hand (slow, stops at the limits)
 *   HOLD A                     home: turn slowly to the limit switch. Do this once before every match
 *   HOLD B                     go to the middle (0)
 *   HOLD dpad left / right     go to +90 / -90
 *   HOLD X                     keep pointing at the same place while you turn the robot by hand
 *
 * CHECK, in this order:
 *   1. Press the switch with a finger: the screen says PRESSED. It says so all the time? Then it is wired or set up wrong.
 *   2. Stick left: it turns LEFT and the angle goes UP. Otherwise flip REVERSE_TURRET.
 *   3. Turn it a quarter by hand: the screen says 90. Otherwise the motor or gear numbers in RobotConfig are wrong.
 *   4. HOLD A, then HOLD B: it stops exactly at the mark. Otherwise change TURRET_SWITCH_DEG by the difference.
 *   5. dpad left / right: fast, and no shaking. Otherwise lower TURRET_KP.
 */
@TeleOp(name = "Test 13: Turret", group = "Tests")
public class Test13Turret extends RobotTest {
    private double holdDirection = Double.NaN;
    private boolean homingDone = false;

    @Override protected String help() {
        return RobotConfig.HAS_TURRET ? "Point the turret at its middle mark NOW. Hands and wires away from the gears."
                : "HAS_TURRET is false in RobotConfig.java, so the turret is switched off.";
    }

    @Override protected void testLoop() {
        double turnRate = Math.toDegrees(robot.turnRate());
        double direction = robot.pose().headingDeg() + robot.turret.angle();
        if (!gamepad1.x) holdDirection = direction;
        if (!gamepad1.a) homingDone = false;

        if (gamepad1.a) {
            if (homingDone) robot.turret.turnByHand(0);
            else homingDone = robot.turret.home();
        } else if (gamepad1.b) {
            robot.turret.pointAt(0, 0);
        } else if (gamepad1.dpad_left) {
            robot.turret.pointAt(90, 0);
        } else if (gamepad1.dpad_right) {
            robot.turret.pointAt(-90, 0);
        } else if (gamepad1.x) {
            double wanted = Math.toRadians(holdDirection - robot.pose().headingDeg());
            robot.turret.pointAt(Math.toDegrees(Pose2d.wrap(wanted)), turnRate);
        } else {
            robot.turret.turnByHand(-gamepad1.right_stick_x);
        }

        telemetry.addLine("right stick = turn   HOLD A = home   HOLD B = middle   HOLD dpad = +/-90   HOLD X = keep pointing there");
        telemetry.addData("Angle", "%.1f degrees", robot.turret.angle());
        telemetry.addData("Speed", "%.0f degrees/s", robot.turret.speed());
        telemetry.addData("Limit switch", robot.turret.switchPressed() ? "PRESSED" : "not pressed");
        telemetry.addData("Homed", robot.turret.homed() ? "yes" : "no");
        robot.addTelemetry(telemetry);
    }
}
