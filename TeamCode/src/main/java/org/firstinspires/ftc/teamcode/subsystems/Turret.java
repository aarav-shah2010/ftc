package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.DigitalChannel;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.TouchSensor;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.config.RobotConfig;
import org.firstinspires.ftc.teamcode.util.Hw;
import org.firstinspires.ftc.teamcode.util.PoseStorage;

/**
 * The turret: turns the launcher and the camera without turning the robot.
 *
 * ANGLES are in degrees from the MIDDLE of its travel, counter-clockwise = +, like everything else.
 * It may go from -TURRET_LIMIT_DEG to +TURRET_LIMIT_DEG and never all the way around, because that would
 * twist the wires. To get to the other side it goes back through the middle.
 *
 * HOW IT KNOWS ITS ANGLE: the motor counts ticks, but only from where it was. So either
 *   - point the turret at its middle mark by hand before INIT, or
 *   - run home(): it turns slowly until it touches the limit switch. The hub remembers this until it is
 *     switched off, so doing it once with Test 13 before a match is enough.
 *
 * SAFETY, in every loop, whoever is in control: it stops at the limits, stops at the switch, gives up
 * when it is blocked, and switches off when no program has told it anything.
 */
public class Turret {
    private static final double TICKS_PER_DEG =
            RobotConfig.TURRET_MOTOR_TICKS_PER_REV * RobotConfig.TURRET_GEAR_RATIO / 360;
    /** Trying to turn this long without moving = something blocks it (or the encoder cable is loose). */
    private static final double STUCK_AFTER_S = 0.5, MOVED_DEG = 1.5;
    /** The switch can only really be pressed this close to where it is mounted. */
    private static final double SWITCH_ROOM_DEG = 20;
    private static final double NOT_HOMED_ROOM_DEG = 10;

    private final DcMotorEx motor;
    private final TouchSensor touchSwitch;       // set up as "REV Touch Sensor"
    private final DigitalChannel digitalSwitch;  // or as "Digital Device"

    private double angle = 0, angleBefore = 0, speed = 0, goal = 0;
    private boolean wasTrying = false;
    private boolean pressed = false;
    private double power = Double.NaN;
    private boolean toldThisLoop = false;
    private String problem = "";
    /** Time since it last really moved, or did not have to. */
    private final ElapsedTime notMoving = new ElapsedTime();
    private double lastMovedAt = 0;

    private boolean homing = false, leavingSwitch = false, touchedOnce = false;
    private double homingFrom = 0;

    public Turret(HardwareMap map) {
        if (!RobotConfig.HAS_TURRET) {
            motor = null;
            touchSwitch = null;
            digitalSwitch = null;
            return;
        }
        motor = Hw.tryGet(map, DcMotorEx.class, RobotConfig.TURRET);
        touchSwitch = map.tryGet(TouchSensor.class, RobotConfig.TURRET_SWITCH);
        digitalSwitch = touchSwitch != null ? null : Hw.tryGet(map, DigitalChannel.class, RobotConfig.TURRET_SWITCH);
        if (digitalSwitch != null) digitalSwitch.setMode(DigitalChannel.Mode.INPUT);
        if (motor == null) return;

        motor.setDirection(RobotConfig.REVERSE_TURRET ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
        motor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER); // the ticks still count, we do the steering ourselves
        // Never reset the ticks: after AUTO, or after homing, they still tell us where the turret is.
        if (!PoseStorage.turretKnown()) PoseStorage.turretMiddleTicks = motor.getCurrentPosition();
        stop();
        read();
    }

    /** Is it there, and not blocked? If not, the robot turns itself to aim, like without a turret. */
    public boolean works() { return motor != null && problem.isEmpty(); }
    /** Degrees from the middle of its travel. */
    public double angle() { return angle; }
    /** Degrees per second. */
    public double speed() { return speed; }
    public double goal() { return goal; }
    public boolean switchPressed() { return pressed; }
    /** True: it touched the switch since the hub was switched on. False: it trusts that you pointed it at its mark. */
    public boolean homed() { return PoseStorage.turretHomed; }
    /** How far it may go to each side. A little less when it was only pointed by hand, because that is never exact. */
    public double limit() { return RobotConfig.TURRET_LIMIT_DEG - (homed() ? 0 : NOT_HOMED_ROOM_DEG); }
    /** What is wrong, or "". */
    public String problem() { return problem; }

    /** Which way the launcher points, seen from the robot's front, in radians. */
    public double direction() { return Math.toRadians(RobotConfig.TURRET_MIDDLE_DEG + angle); }

    // ------------------------------------------------------------------ every loop
    /** Called by Robot.update(). */
    public void update() {
        if (motor == null) return;
        if (!toldThisLoop) stop(); // the program stopped talking to it
        toldThisLoop = false;
        read();
    }

    private void read() {
        angleBefore = angle;
        angle = (motor.getCurrentPosition() - PoseStorage.turretMiddleTicks) / TICKS_PER_DEG;
        speed = motor.getVelocity() / TICKS_PER_DEG;
        // Both kinds of switch are "active-low": pressed = the signal is OFF.
        pressed = touchSwitch != null ? touchSwitch.isPressed() : digitalSwitch != null && !digitalSwitch.getState();
    }

    // ------------------------------------------------------------------ telling it what to do. Call one of these EVERY loop
    /**
     * Turn to this angle and stay there.
     * @param robotTurnRate how fast the robot turns, degrees per second. The turret turns the other way
     *                      just as fast, so it keeps pointing at the same place.
     */
    public void pointAt(double degrees, double robotTurnRate) {
        goal = clamp(degrees, limit());
        double error = goal - angle;
        double wanted = clamp(RobotConfig.TURRET_KP * error - robotTurnRate, // degrees per second
                RobotConfig.TURRET_MAX_POWER * RobotConfig.TURRET_TOP_SPEED);
        // Brake in time for the limit, also when the robot is turning fast.
        double room = Math.max(0, limit() - Math.copySign(1, wanted) * angle);
        wanted = clamp(wanted, RobotConfig.TURRET_KP * room);
        double p = wanted / RobotConfig.TURRET_TOP_SPEED + RobotConfig.TURRET_KD * (wanted - speed);
        if (Math.abs(error) > 0.5) p += Math.copySign(RobotConfig.TURRET_FRICTION, error);
        run(clamp(p, RobotConfig.TURRET_MAX_POWER));
    }

    /** Turn by hand, -1..1. Still stops at the limits. Stays where it is at 0. */
    public void turnByHand(double stick) {
        if (Math.abs(stick) < 0.05) {
            pointAt(goal, 0);
            return;
        }
        // Slower close to a limit, so it does not run into the bump stop.
        double room = limit() - Math.copySign(1, stick) * angle;
        double most = clamp(room * RobotConfig.TURRET_KP / RobotConfig.TURRET_TOP_SPEED, RobotConfig.TURRET_HAND_POWER);
        goal = angle;
        run(stick * Math.max(0, most));
    }

    /**
     * Find the limit switch: touch it, back off a little, and touch it again more slowly. Returns true when it is done, or gave up (see problem()).
     * After this the angle is exact, whatever it was before.
     */
    public boolean home() {
        if (motor == null) return true;
        int toSwitch = RobotConfig.TURRET_SWITCH_DEG < 0 ? -1 : 1;
        if (!homing) {
            homing = true;
            leavingSwitch = touchedOnce = pressed;
            homingFrom = angle;
            problem = "";
            notMoving.reset();
        }
        double travelled = Math.abs(angle - homingFrom);
        if (leavingSwitch && pressed && travelled > SWITCH_ROOM_DEG) return homingFailed("the limit switch is always pressed");
        if (travelled > 360) return homingFailed("never reached the limit switch");
        if (leavingSwitch) {
            if (!pressed && travelled > 3) {
                leavingSwitch = false;
                homingFrom = angle;
            }
            run(-toSwitch * RobotConfig.TURRET_HOMING_POWER);
        } else if (pressed && !touchedOnce) {
            touchedOnce = leavingSwitch = true;
            homingFrom = angle;
            run(0);
        } else if (pressed) {
            // It was pressed somewhere between the last loop and this one: take the middle.
            double at = (angle + angleBefore) / 2;
            PoseStorage.turretMiddleTicks += (at - RobotConfig.TURRET_SWITCH_DEG) * TICKS_PER_DEG;
            PoseStorage.turretHomed = true;
            homing = false;
            read();
            goal = angle;
            stop();
            return true;
        } else {
            run(toSwitch * RobotConfig.TURRET_HOMING_POWER * (touchedOnce ? 0.5 : 1));
        }
        if (!problem.isEmpty()) return homingFailed(problem);
        return false;
    }

    public void stop() {
        homing = false;
        send(0);
    }

    // ------------------------------------------------------------------ the only way to the motor
    private void run(double p) {
        toldThisLoop = true;
        if (motor == null) return;
        if (!homing) {
            if (!problem.isEmpty()) p = 0;
            if (p > 0 && angle >= limit()) p = 0;
            if (p < 0 && angle <= -limit()) p = 0;
            boolean atSwitch = pressed && Math.abs(angle - RobotConfig.TURRET_SWITCH_DEG) < SWITCH_ROOM_DEG;
            if (atSwitch && p * RobotConfig.TURRET_SWITCH_DEG > 0) p = 0;
        }
        boolean trying = Math.abs(p) >= RobotConfig.TURRET_STUCK_POWER;
        if (!trying || !wasTrying || Math.abs(angle - lastMovedAt) > MOVED_DEG) {
            notMoving.reset();
            lastMovedAt = angle;
        }
        wasTrying = trying;
        if (notMoving.seconds() > STUCK_AFTER_S) {
            problem = "blocked at " + Math.round(angle) + " degrees (or its encoder cable is loose)";
            p = 0;
        }
        send(p);
    }

    private void send(double p) {
        if (motor == null || p == power) return;
        power = p;
        motor.setPower(p);
    }

    private boolean homingFailed(String why) {
        stop();
        problem = why;
        return true;
    }

    private static double clamp(double value, double limit) { return Math.max(-limit, Math.min(limit, value)); }

    /** For the screen. */
    public String status() {
        if (motor == null) return "NOT FOUND, so the robot turns itself to aim";
        if (!problem.isEmpty()) return "STOPPED: " + problem;
        return String.format(java.util.Locale.US, "%.0f of %.0f degrees%s", angle, goal,
                homed() ? "" : "  (not homed: it must point at its mark at INIT)");
    }
}
