package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.config.RobotConfig;
import org.firstinspires.ftc.teamcode.dashboard.Dashboard;
import org.firstinspires.ftc.teamcode.odometry.Odometry;
import org.firstinspires.ftc.teamcode.subsystems.FlowerArm;
import org.firstinspires.ftc.teamcode.subsystems.Intake;
import org.firstinspires.ftc.teamcode.subsystems.Launcher;
import org.firstinspires.ftc.teamcode.subsystems.MecanumDrive;
import org.firstinspires.ftc.teamcode.subsystems.Turret;
import org.firstinspires.ftc.teamcode.util.Hw;
import org.firstinspires.ftc.teamcode.util.Pose2d;
import org.firstinspires.ftc.teamcode.vision.Vision;

import java.util.List;

/** The whole robot. Build one in every OpMode and call update() once per loop. */
public class Robot {
    public final MecanumDrive drive;
    public final Odometry odometry;
    public final Intake intake;
    public final Launcher launcher;
    /** Always there, also without a turret on the robot. Then turret.works() is false. */
    public final Turret turret;
    public final FlowerArm flowerArm;
    public final Vision vision;

    private final List<LynxModule> hubs;
    private final List<VoltageSensor> voltageSensors;
    private final ElapsedTime loopTimer = new ElapsedTime();
    private double loopMs = 0;
    private Pose2d lastPose;
    private double vx, vy, turnRate;

    /** In an OpMode: new Robot(this) */
    public Robot(OpMode opMode) {
        Dashboard.programStarting(opMode);
        HardwareMap map = opMode.hardwareMap;
        Hw.missing.clear();
        // Bulk reads: one USB transaction per hub per loop for all encoders = much faster loops.
        hubs = map.getAll(LynxModule.class);
        for (LynxModule hub : hubs) hub.setBulkCachingMode(LynxModule.BulkCachingMode.MANUAL);

        drive = new MecanumDrive(map);
        odometry = new Odometry(map, drive);
        intake = new Intake(map);
        launcher = new Launcher(map);
        turret = new Turret(map);
        flowerArm = new FlowerArm(map);
        vision = new Vision(map);
        voltageSensors = map.getAll(VoltageSensor.class);
        Dashboard.robotReady(this);
        loopTimer.reset();
    }

    /** Refresh sensors and odometry. Call exactly once at the top of every loop. */
    public void update() {
        for (LynxModule hub : hubs) hub.clearBulkCache();
        odometry.update();
        loopMs = loopTimer.milliseconds();
        loopTimer.reset();
        turret.update();
        launcher.countBalls();
        intake.countBalls();
        measureSpeed(loopMs / 1000);
        Dashboard.record(this); // live data for the laptop
    }

    public Pose2d pose() { return odometry.getPose(); }

    /** Where the launcher is on the field. Its heading is the way a ball flies. */
    public Pose2d launcherPose() {
        Pose2d p = pose();
        if (!RobotConfig.HAS_TURRET) {
            return Pose2d.ofRadians(p.x, p.y, p.heading + (RobotConfig.LAUNCHES_BACKWARD ? Math.PI : 0));
        }
        return inFront(p, RobotConfig.TURRET_FORWARD_IN).turned(turret.direction());
    }

    /** Where the camera is on the field. Its heading is the way it looks. */
    public Pose2d cameraPose() {
        if (RobotConfig.HAS_TURRET) return inFront(launcherPose(), RobotConfig.TURRET_CAMERA_FORWARD_IN);
        return inFront(pose(), RobotConfig.CAMERA_FORWARD_IN).turned(RobotConfig.CAMERA_FACES_BACK ? Math.PI : 0);
    }

    private static Pose2d inFront(Pose2d p, double inches) {
        return Pose2d.ofRadians(p.x + inches * Math.cos(p.heading), p.y + inches * Math.sin(p.heading), p.heading);
    }

    /** How fast the robot moves on the field, in/s, and turns, radians/s (counter-clockwise = +). */
    public double vx() { return vx; }
    public double vy() { return vy; }
    public double turnRate() { return turnRate; }

    /** Move our idea of the position a little (the camera knows better), without it looking like a jump. */
    public void correctPosition(double dx, double dy) {
        Pose2d p = pose();
        odometry.setPose(Pose2d.ofRadians(p.x + dx, p.y + dy, p.heading));
        if (lastPose != null) lastPose = Pose2d.ofRadians(lastPose.x + dx, lastPose.y + dy, lastPose.heading);
    }

    private void measureSpeed(double seconds) {
        Pose2d now = pose();
        boolean usable = lastPose != null && seconds > 0.001 && seconds < 0.5 && now.distanceTo(lastPose) < 10;
        if (usable) { // smoothed a little, because one loop is a very short time
            vx += 0.5 * ((now.x - lastPose.x) / seconds - vx);
            vy += 0.5 * ((now.y - lastPose.y) / seconds - vy);
            turnRate += 0.5 * (Pose2d.wrap(now.heading - lastPose.heading) / seconds - turnRate);
        } else if (lastPose != null) {
            vx = vy = turnRate = 0;
        }
        lastPose = now;
    }

    public double loopMs() { return loopMs; }

    /** Battery voltage. A fresh reading takes a few ms, so don't ask every loop. */
    public double batteryVolts() {
        double lowest = Double.POSITIVE_INFINITY;
        for (VoltageSensor sensor : voltageSensors) {
            double volts = sensor.getVoltage();
            if (volts > 0) lowest = Math.min(lowest, volts);
        }
        return Double.isInfinite(lowest) ? 0 : lowest;
    }

    public void stopAll() {
        drive.stop();
        intake.stop();
        launcher.stop();
        turret.stop();
    }

    public void addTelemetry(Telemetry t) {
        t.addData("Position (x, y, heading)", pose());
        t.addData("Odometry", odometry.status());
        t.addData("Launcher rpm", "%.0f / %.0f %s", launcher.getRpm(), launcher.getTargetRpm(),
                launcher.atSpeed() ? "READY" : "");
        if (RobotConfig.HAS_TURRET) t.addData("Turret", turret.status());
        t.addData("Loop", "%.0f ms", loopMs);
        if (!Hw.missing.isEmpty()) t.addData("NOT FOUND in config", Hw.missingSummary());
    }
}
