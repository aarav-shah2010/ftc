package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.config.RobotConfig;
import org.firstinspires.ftc.teamcode.util.Hw;

/**
 * The arm that helps get POLLEN out of a FLOWER: one servo with two positions, IN and OUT.
 * It does nothing until both positions are measured with Test 14, so it can't break anything.
 */
public class FlowerArm {
    private final Servo servo;
    private boolean isOut = false;

    public FlowerArm(HardwareMap map) {
        servo = RobotConfig.HAS_TURRET ? Hw.tryGet(map, Servo.class, RobotConfig.FLOWER_ARM) : null;
    }

    public static boolean measured() { return RobotConfig.FLOWER_ARM_IN != RobotConfig.FLOWER_ARM_OUT; }

    public boolean isOut() { return isOut; }

    public void out() { move(true); }
    public void in() { move(false); }

    private void move(boolean out) {
        if (servo == null || !measured()) return;
        isOut = out;
        servo.setPosition(out ? RobotConfig.FLOWER_ARM_OUT : RobotConfig.FLOWER_ARM_IN);
    }
}
