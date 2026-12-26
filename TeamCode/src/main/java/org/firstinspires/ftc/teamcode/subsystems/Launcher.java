package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.config.RobotConfig;
import org.firstinspires.ftc.teamcode.util.Hw;

/**
 * The launcher: a flywheel motor plus a feeder that pushes balls into it. The StarterBot's feeder is the
 * "windmill" continuous-rotation servo. The turret robot has a feeder motor, and a servo that moves the hood.
 * Balls are only fed while the flywheel is at speed, so every shot
 * leaves at the same speed (consistent shots = more HIVE TIPS).
 */
public class Launcher {
    private final DcMotorEx fly, fly2;
    /** The windmill servo, or the feeder motor on the turret robot. */
    private final DcMotorSimple feeder;
    private final Servo hood;
    private double hoodPosition = Double.NaN;

    private double targetRpm = 0;
    private boolean motorsCommanded = false;

    // Counting balls
    private int launched = 0;
    private boolean fullSpeed = false;
    private final ElapsedTime sinceFed = new ElapsedTime();

    public Launcher(HardwareMap map) {
        fly = Hw.tryGet(map, DcMotorEx.class, RobotConfig.FLYWHEEL);
        DcMotorEx second = map.tryGet(DcMotorEx.class, RobotConfig.FLYWHEEL_2); // optional, not reported
        fly2 = second;
        boolean turretRobot = RobotConfig.HAS_TURRET;
        feeder = turretRobot ? Hw.tryGet(map, DcMotor.class, RobotConfig.FEEDER_MOTOR)
                : Hw.tryGet(map, CRServo.class, RobotConfig.FEEDER_SERVO);
        hood = turretRobot ? Hw.tryGet(map, Servo.class, RobotConfig.HOOD) : null;
        if (feeder != null) {
            feeder.setDirection((turretRobot ? RobotConfig.REVERSE_FEEDER_MOTOR : RobotConfig.REVERSE_FEEDER)
                    ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
        }

        setup(fly, RobotConfig.REVERSE_FLYWHEEL);
        setup(fly2, RobotConfig.REVERSE_FLYWHEEL_2);
        feedOff();
    }

    private static void setup(DcMotorEx m, boolean reverse) {
        if (m == null) return;
        m.setDirection(reverse ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
        m.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT); // coast down, don't stress the gearbox
        m.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        m.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        m.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, new PIDFCoefficients(
                RobotConfig.FLY_P, RobotConfig.FLY_I, RobotConfig.FLY_D, RobotConfig.FLY_F));
    }

    public boolean present() { return fly != null; }

    // ---------------------------------------------------------------- flywheel
    public void spinUp() { setRpm(RobotConfig.LAUNCH_RPM); }

    public void setRpm(double rpm) {
        if (rpm == targetRpm && motorsCommanded) return; // skip repeat commands: faster loops
        motorsCommanded = true;
        if (rpm > targetRpm * 1.02) fullSpeed = false; // asked for more: being slower now is not a ball
        targetRpm = rpm;
        if (rpm > 0) moveHood(RobotConfig.LAUNCH_ANGLE_DEG);
        double ticksPerSec = rpm / 60.0 * RobotConfig.FLYWHEEL_TICKS_PER_REV;
        if (fly != null) fly.setVelocity(ticksPerSec);
        if (fly2 != null) fly2.setVelocity(ticksPerSec);
    }

    public void stop() {
        feedOff();
        if (targetRpm == 0 && motorsCommanded) return;
        motorsCommanded = true;
        targetRpm = 0;
        if (fly != null) fly.setPower(0);
        if (fly2 != null) fly2.setPower(0);
    }

    public double getTargetRpm() { return targetRpm; }

    public double getRpm() {
        if (fly == null) return 0;
        return fly.getVelocity() / RobotConfig.FLYWHEEL_TICKS_PER_REV * 60.0;
    }

    /** True when the flywheel is spinning at the target speed. Always true without a flywheel (so code never hangs). */
    public boolean atSpeed() {
        if (fly == null) return targetRpm > 0;
        return targetRpm > 0 && Math.abs(getRpm() - targetRpm) < RobotConfig.LAUNCH_RPM_TOLERANCE;
    }

    // ---------------------------------------------------------------- hood
    /** Both ends measured? Until then we don't move it. */
    public static boolean hoodMeasured() { return RobotConfig.HOOD_STEEP_POSITION != RobotConfig.HOOD_FLAT_POSITION; }

    /** Set how steeply balls leave, in degrees up from level. It never goes past the two measured ends. */
    private void moveHood(double degrees) {
        if (hood == null || !hoodMeasured()) return;
        double k = (degrees - RobotConfig.HOOD_FLAT_DEG) / (RobotConfig.HOOD_STEEP_DEG - RobotConfig.HOOD_FLAT_DEG);
        k = Math.max(0, Math.min(1, k));
        double position = RobotConfig.HOOD_FLAT_POSITION + k * (RobotConfig.HOOD_STEEP_POSITION - RobotConfig.HOOD_FLAT_POSITION);
        if (position == hoodPosition) return;
        hoodPosition = position;
        hood.setPosition(position);
    }

    // ---------------------------------------------------------------- feeder
    private double feederPower = Double.NaN;

    public void feedOn() { setFeeder(RobotConfig.FEEDER_POWER); }
    public void feedOff() { setFeeder(0); }

    public boolean feeding() { return feederPower > 0; }

    private void setFeeder(double power) {
        if (feeder == null || power == feederPower) return;
        feederPower = power;
        feeder.setPower(power);
    }

    // ---------------------------------------------------------------- counting balls
    /** How many balls have gone through since the program started. Each one slows the wheel down for a moment. */
    public int launched() { return launched; }

    /** Called by Robot.update(), every loop. */
    public void countBalls() {
        if (fly == null || targetRpm <= 0) {
            fullSpeed = false;
            return;
        }
        if (feeding()) sinceFed.reset();
        double rpm = getRpm();
        if (rpm > targetRpm - RobotConfig.LAUNCH_RPM_TOLERANCE) {
            fullSpeed = true;
        } else if (fullSpeed && rpm < targetRpm * (1 - RobotConfig.LAUNCH_DIP) && sinceFed.seconds() < 0.3) {
            launched++;
            fullSpeed = false; // wait until it is back at speed before counting the next one
        }
    }
}
