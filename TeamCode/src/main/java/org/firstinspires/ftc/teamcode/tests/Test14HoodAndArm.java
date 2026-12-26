package org.firstinspires.ftc.teamcode.tests;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.config.RobotConfig;
import org.firstinspires.ftc.teamcode.util.Buttons;

/**
 * Find the servo positions for the launcher's hood and the flower arm. Works with HAS_TURRET on or off.
 *
 *   X = pick the hood     B = pick the flower arm
 *   dpad up / down = move it a little (0.01)     dpad left / right = move it 0.05
 *
 * Nothing moves until you press the dpad. The FIRST press may jump, because a servo can't tell us where it
 * is: keep your fingers away. Stop before it pushes against anything.
 *
 * Copy the numbers into RobotConfig (the end of the file):
 *   hood: at both ends, measure how steeply a ball leaves, in degrees UP FROM LEVEL
 *         -> HOOD_STEEP_POSITION + HOOD_STEEP_DEG, HOOD_FLAT_POSITION + HOOD_FLAT_DEG
 *   arm:  -> FLOWER_ARM_IN, FLOWER_ARM_OUT
 */
@TeleOp(name = "Test 14: Hood and Flower Arm", group = "Tests")
public class Test14HoodAndArm extends LinearOpMode {
    @Override public void runOpMode() {
        String[] names = {RobotConfig.HOOD, RobotConfig.FLOWER_ARM};
        double[] position = {0.5, 0.5};
        Buttons pad = new Buttons(gamepad1);
        int pick = 0;
        while (opModeInInit() || opModeIsActive()) {
            pad.update();
            if (pad.x()) pick = 0;
            if (pad.b()) pick = 1;
            double step = pad.up() ? 0.01 : pad.down() ? -0.01 : pad.right() ? 0.05 : pad.left() ? -0.05 : 0;
            Servo servo = hardwareMap.tryGet(Servo.class, names[pick]);
            if (servo != null && step != 0 && opModeIsActive()) {
                position[pick] = Math.max(0, Math.min(1, position[pick] + step));
                servo.setPosition(position[pick]);
            }
            telemetry.addLine("X = hood   B = flower arm   dpad = move");
            telemetry.addLine("The first press may JUMP. Fingers away!");
            for (int i = 0; i < names.length; i++) {
                telemetry.addLine((i == pick ? "> " : "   ") + names[i] + (hardwareMap.tryGet(Servo.class, names[i]) == null
                        ? "  NOT FOUND in the configuration" : String.format("  %.2f", position[i])));
            }
            telemetry.update();
        }
    }
}
