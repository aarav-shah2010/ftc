# BIOBUZZ Robot Code (FTC 2026-27, team 39734)

The code for our robot: driving, Auto, an autopilot that aims and launches by itself, a live dashboard, and a test for every part.

**New here? Do sections 1 to 4 in order.** You can do all of it except section 3 without a robot.

| I want to... | Go to |
|---|---|
| Get the code and try it on my laptop | [1. Set up your computer](#1-set-up-your-computer) and [2. Try it without a robot](#2-try-it-without-a-robot) |
| Put it on the robot and test a part | [3. Put it on the robot](#3-put-it-on-the-robot) |
| **Change something** | [4. Change the code (pull requests only)](#4-change-the-code-pull-requests-only) |
| Drive in a match | [5. What the robot does in a match](#5-what-the-robot-does-in-a-match) |
| Wire the robot | [6. Wiring and robot configuration](#6-wiring-and-robot-configuration) |
| Understand the turret | [7. The turret](#7-the-turret) |
| Find the right file | [8. How the code is organized](#8-how-the-code-is-organized) |
| Fix a problem | [10. When something goes wrong](#10-when-something-goes-wrong) |

> **Status:** everything builds and works in our **simulator**. The match code, the autopilot and the turret have **not been tested on the real robot yet**. The simulator proves the logic, not the numbers: do the [first robot day checklist](#first-robot-day-checklist) before trusting it.

---

## 1. Set up your computer

You need to do this once. It takes about 30 minutes, mostly downloading.

1. Install [Android Studio](https://developer.android.com/studio) and [Git](https://git-scm.com/downloads).
2. Get the code. In a terminal:
   ```bash
   git clone https://github.com/aarav-shah2010/ftc.git
   ```
3. In Android Studio choose **Open** and pick the `ftc` folder. Wait until the bar at the bottom is finished. The first time takes a few minutes.
4. Check that it works. Open the **Terminal** tab at the bottom of Android Studio and run:
   ```bash
   ./gradlew :TeamCode:testDebugUnitTest
   ```
   On Windows, type `gradlew.bat` instead of `./gradlew`. **BUILD SUCCESSFUL** means you are ready.

**It can't find Java?** On a Mac, run this in the same terminal first. It uses the Java inside Android Studio:
```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

All of our code is in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/`. The other folders belong to the FTC SDK. Don't change those.

---

## 2. Try it without a robot

**Watch a pretend robot play Auto.** Start it, then open <http://localhost:8090/dashboard>. Press Ctrl+C to stop it.
```bash
./gradlew :TeamCode:dashboardDemo --args=auto
```
```bash
./gradlew :TeamCode:dashboardDemo --args=turret
```
The second one is the robot with the turret: the white line on the map is where it points. Without `--args` you can drive the robot yourself from the page.

**Run all the tests.** This plays more than 100 full matches with the real code on a pretend field, in about a minute:
```bash
./gradlew :TeamCode:testDebugUnitTest
```

**Run only one of them**, for example the turret:
```bash
./gradlew :TeamCode:testDebugUnitTest --tests "*TurretSimTest"
```

| Test | What it checks |
|---|---|
| `AutoRedSimTest`, `AutoBlueSimTest` | 80 full Autos: it scores, PARKS, and follows the rules |
| `AutoTroubleSimTest` | No camera, empty FLOWERS, a partner that TIPS our HIVE, a cable falling out |
| `TeleOpSimTest` | 24 full TeleOps with a pretend driver |
| `TurretSimTest` | Turret limits, homing, jams, broken switch, and full matches with the turret |
| `EveryOpModeSimTest` | Every program starts, stops, and moves nothing before START |
| `DrivingSimTest`, `PodCalibrationSimTest`, `DashboardSimTest` | Driving, odometry and the dashboard |

**When a test fails,** open the report it links to (`TeamCode/build/reports/tests/testDebugUnitTest/index.html`) and read the first line of the red one. It says in words what went wrong.

---

## 3. Put it on the robot

### Upload the code
**With a cable (best):**
1. Turn the robot on. Plug a USB-C **data** cable from the laptop into the Control Hub's **USB-C** port. The USB-A ports don't work for this.
2. In Android Studio, next to the green ▶ at the top, pick **TeamCode** and the **REV Control Hub**.
3. Press ▶ and wait for "Launch succeeded".

**Or with Wi-Fi and a browser:**
1. Get the app: download the APK from the [latest release](https://github.com/aarav-shah2010/ftc/releases/latest), or build your own with `./gradlew :TeamCode:assembleDebug`. It lands in `TeamCode/build/outputs/apk/debug/`.
2. Join the hub's Wi-Fi (`39734-RC`) and open `http://192.168.43.1:8080`, then click **Manage**.
3. Under **Update Robot Controller App**, choose the APK and click **Update**.
4. Stay on that Wi-Fi until the page says it is finished. The hub restarts its app.

### Test one part at a time
On the Driver Hub, all of these are in the TeleOp list, group **Tests**. Each one shows its buttons on the screen. Do them in this order on a new robot.

**Safety:** put the robot on a box for the tests that say so. Wear safety glasses for anything that launches. One person always has a finger on STOP.

| Test | Robot | What to check | If it's wrong |
|---|---|---|---|
| **00: Robot Check** | anywhere | Every part says OK. Run this before every match too | Fix the name in Configure Robot, or the cable |
| **01: What's Connected** | on a box | Lists every device. Spin one motor at a time | |
| **02: Drive Motors** | on a box | X / Y / A / B each spin the right wheel, **forward**, ticks go **up** | Flip that wheel's `REVERSE_...` |
| **03: Odometry** | on the floor | Push forward: x up. Push left: y up. Press X to measure the pods (it spins!) and copy the 2 numbers | Flip `REVERSE_FORWARD_POD` / `REVERSE_STRAFE_POD` |
| **04: Auto Driving** | 5 ft of space | Drives 48 in, turns, makes a square, and ends on its tape mark | Lower `MOVE_KP` / `TURN_KP` if it shakes |
| **05: Intake** | on a box | Everything pulls balls **in** | Flip `REVERSE_INTAKE...` |
| **06: Launcher** | on a box | The launcher speeds up and holds its speed, and the feeder feeds | `REVERSE_FLYWHEEL`, `REVERSE_FEEDER`, `REVERSE_FEEDER_MOTOR` |
| **07: Camera** | on the floor | Sees POLLEN and the HIVE tags | See the Limelight setup in [section 9](#9-the-dashboard-and-the-camera) |
| **08: Hive Aim** (StarterBot) | near the HIVE, back toward it | Hold A: turns to the upward CELL | `AIM_TURN_KP`, `AIM_TX_OFFSET_DEG` |
| **09: Collect Pollen** | balls on the floor, **camera facing the front** (skip it otherwise) | Finds and picks up balls. **Count them yourself** | `CHASE_STOP_AREA`, `REACH_SIDE_BALLS` |
| **10: Auto Steps** | on the field | Runs the Auto moves one at a time: each FLOWER, the GARDEN, launch, PARK | `FLOWER_DOCK_IN`, `GARDEN`, `FLOWER_SECONDS` |
| **11: Dashboard Control** | clear space | Move the robot from the laptop, see [section 9](#9-the-dashboard-and-the-camera) | |
| **12: Shot Tuning** | on the field, at Start 1 red | **The most important one.** Hold A: it aims and launches. Too short / too long: dpad up / down | Copy `LAUNCH_SPEED_SHARE` into `RobotConfig.java` |
| **13: Turret** | on a box | The 5 checks in [section 7](#first-time-the-turret-is-on-the-robot) | `REVERSE_TURRET`, `TURRET_SWITCH_DEG`, `TURRET_KP` |
| **14: Hood and Flower Arm** | on a box | Finds the servo positions for both ends | Copy them into `HOOD_...` and `FLOWER_ARM_...` |

### First robot day checklist
Do these in order. The autopilot in TeleOp needs steps 1 to 3 too.
- [ ] **1. Odometry.** Test 03 is right: push the robot 48 in and it says 48. Aiming depends on this.
- [ ] **2. Measure the launcher.** `LAUNCH_ANGLE_DEG` (how steep the ball leaves), `LAUNCH_HEIGHT_IN` and `LAUNCH_EXIT_FROM_CENTER_IN` are **our best guess**. Film a shot from the side.
- [ ] **3. Test 12.** Launch from about 45, 55 and 65 in and set `LAUNCH_SPEED_SHARE`.
- [ ] **4. Camera tilt.** Test 12 also shows what `CAMERA_TILT_DEG` should be. Copy it, then you can set `CAMERA_CORRECTS_POSITION = true`.
- [ ] **5. Test 10.** Check that the intake really pulls POLLEN out of the FLOWERS, and how far away the robot must stand (`FLOWER_DOCK_IN`). Do red, then blue.
- [ ] **6. Full Auto, slowly.** Set `TOP_SPEED = 30` first. Raise it to 60 when it drives cleanly.

Until then, use **Simple Auto - LEAVE only**.

Every number you measure goes into `config/RobotConfig.java`, and then into a pull request. Otherwise the next person who uploads the code loses it.

---

## 4. Change the code (pull requests only)

**Nobody pushes to `main`.** `main` is what goes on the robot, so it must always work. You make your change on your own **branch** (a copy with a name), and open a **pull request** (PR): a page where a teammate looks at it before it goes into `main`.

**First time only:** ask the owner of the repo to add you under *Settings → Collaborators* on GitHub. Not added yet? Press **Fork** on GitHub and clone your fork instead. Everything below stays the same.

### Step by step
1. **Start from the newest code.**
   ```bash
   git switch main
   ```
   ```bash
   git pull
   ```
2. **Make a branch.** Name it after what you are doing, with dashes and no spaces.
   ```bash
   git switch -c fix-intake-speed
   ```
3. **Change the code.** One thing per pull request. Is it a number or a name? Then it belongs in `config/RobotConfig.java`.
4. **Test it.** It must say **BUILD SUCCESSFUL**:
   ```bash
   ./gradlew :TeamCode:testDebugUnitTest
   ```
   Then run that part's test on the robot, if you have it ([section 3](#test-one-part-at-a-time)).
5. **Save it (commit).** Look at what you changed first, so nothing gets in by accident.
   ```bash
   git status
   ```
   ```bash
   git add TeamCode
   ```
   ```bash
   git commit -m "Intake: slow down to 80% so balls don't bounce out"
   ```
   Changed the README too? Then also run `git add README.md`.
6. **Send your branch to GitHub.**
   ```bash
   git push -u origin fix-intake-speed
   ```
7. **Open the pull request.** Go to [the repo](https://github.com/aarav-shah2010/ftc). GitHub shows a yellow bar with **Compare & pull request**. Click it, fill in what changed and how you tested it, and press **Create pull request**.
8. **Ask a teammate to review it**, under *Reviewers* on the right. Do they want something changed? Change it, then commit and push again (steps 4 to 6). The pull request updates by itself.
9. **Merge it** when a teammate has approved it: press **Merge pull request**, then **Delete branch**. Go back to step 1 for your next change.

### Reviewing someone else's pull request
- Open **Files changed** and read it. Don't understand a line? Click the + next to it and ask.
- Did they run the tests? Does a changed number say where it came from?
- Want to try it on the robot? Get their branch, then upload it like in section 3:
  ```bash
  git fetch
  ```
  ```bash
  git switch their-branch-name
  ```
- Then press **Review changes → Approve**, or **Request changes** and say what.

### If you are stuck
| Problem | What to do |
|---|---|
| I already changed things on `main` | Not lost: `git switch -c my-branch` takes your changes along. Go on from step 4 |
| I already **committed** on `main`, but did not push | The same command works. Then fix your `main` with `git branch -f main origin/main` |
| "This branch has conflicts" | Someone changed the same lines. Run `git pull origin main` on your branch, open the files with `<<<<<<<` in them, keep the right lines, then test, commit and push |
| The change broke the robot after merging | Open the merged pull request and press **Revert**. That makes a new pull request that undoes it |

### House rules
- Numbers and device names go in `RobotConfig.java`, never in the middle of the code.
- A changed device name or port? Tell the building team **before** you merge.
- Never put passwords in the code. Everyone can see this repo.
- New program? Add it to the list in `EveryOpModeSimTest.java`, so the simulator tries it too.

---

## 5. What the robot does in a match

### Autonomous (30 s): `RED Auto - BIOBUZZ` or `BLUE Auto - BIOBUZZ`
No drivers touch anything. The robot makes its own plan and **makes a new one after every step**. When everything works, it looks like this:

| About | What the robot does | Points |
|---|---|---|
| 0-3 s | Drives off the wall while the launcher spins up, and launches 3 POLLEN into the upward CELL. With the 3 NECTAR already in there, the HIVE **TIPS** | **LEAVE: 3, TIP: 20** |
| 3-5 s | Picks up 3 POLLEN from our GARDEN | |
| 5-11 s | Drives to the other side, where the raised CELL is now, and launches 4 | |
| 11-18 s | Takes 4 POLLEN out of the bottom of the far FLOWER and launches them: the second **TIP** | **TIP: 20** |
| 18-28 s | If one missed: gets 4 more from the side FLOWER and finishes the TIP. If not, it just loads up for TeleOp | |
| by 30 s | Drives into our LOADING ZONE | **PARK: 5** |

That is **48 points**. A third TIP would need 19 balls, and one robot can only reach 15. Balls that are left in a CELL score nothing in Auto (they count at the end of the match).

**Before the match (during INIT)**, the drive coach sets these on gamepad 1. The screen shows what's selected:

| Button | Option |
|---|---|
| Dpad up / down | Start position. **1:** front on the audience wall, behind our raised CELL (faster). **2:** front on the drivers' wall |
| Dpad left / right | Wait 0-15 s before moving, so we don't crash into our partner |
| X | Which POLLEN to collect: everything, not the side FLOWER, not the far FLOWER, or only our pre-loads. Agree on this with your partner |
| Y | Park on / off |

There is also a backup, **`Simple Auto - LEAVE only`**: it drives 24 in straight forward and stops. It works for both alliances with no camera, launcher or measured field positions.

INIT also shows **"Hive tags seen"**, which is a quick check that the camera works before the match starts.

### TeleOp (2:00): `RED TeleOp - BIOBUZZ` or `BLUE TeleOp - BIOBUZZ`
- The Auto automatically picks the matching TeleOp.
- The robot remembers its position from Auto.
- It starts with the **AUTOPILOT ON**: the driver drives, and the robot does the rest.
- **The launcher spins up by itself after START.** Keep hands and faces away, or press **X** first.

**Autopilot ON: driver (gamepad 1)**

| Control | What it does |
|---|---|
| **Left stick** | Drive. Up = away from you, whichever way the robot faces. The intake is always on and points where you drive, so just drive over POLLEN |
| **Let go of the stick near the HIVE** | It moves to a good spot if needed, aims, and launches until it is empty |
| Drive toward a FLOWER | It lines itself up. Keep pushing until the POLLEN is in |
| A (hold) | Drives to the best launch spot and launches |
| B (hold) | Drives to the LOADING ZONE and PARKS |
| Right stick | Turn by hand. This always wins |
| **Left bumper (hold)** | Intake off. **No ball sensor? Hold this when you have 4** (rule G407) |
| Left trigger / right bumper (hold) | Spit balls out / slow mode |
| Dpad left | "The other CELL is up", if the robot got it wrong |
| Back / Share | Reset "forward". Point the robot straight away from you first |
| **X** | **Autopilot off / on** |

**Autopilot OFF: driver (gamepad 1).** The same as our first test program: left stick drives, right stick turns, triggers run the intake, right bumper is slow. Y switches to field-centric. Hold the left bumper to aim at the HIVE. Hold A to chase POLLEN (only with the camera facing the front).

**Operator (gamepad 2), only needed to help out**

| Control | What it does |
|---|---|
| Right bumper (hold) | Launch by hand. It still waits until the launcher is up to speed |
| Dpad up / down | Autopilot on: shots 1% faster / slower. Off: launcher ±100 rpm |
| A | Launcher on / off (autopilot off) |
| X | "The other CELL is up" |
| Triggers | Intake in / out |
| Left stick sideways | Turret by hand (only with the turret) |
| Back / Share (hold) | Home the turret: find its limit switch again |
| Y | Flower arm out / in |

**Buzzes:** 3 short = the HIVE TIPPED, go to the other side. 2 short = 1:00 left, FLOWER scoring opens. Long = go PARK now (hold B).

**If Auto did not run before TeleOp,** the screen asks where the robot stands. Put it **exactly** there and choose the spot with dpad up / down. The autopilot aims from that position.

### The robot's "brain", in plain words
It is **not a chatbot (LLM)**. An LLM needs far more memory than the Control Hub's 1 GB, it takes seconds to answer, and there is no internet in a match. This runs on the hub, thinks many moves ahead, and gives the same answer every time:

| Part | File | What it does |
|---|---|---|
| Eyes | `vision/Vision.java` | The Limelight sees the HIVE's AprilTags |
| Which CELL is up? | `brain/HiveTracker.java` | Combines tags it sees, tags that disappear, and counting balls |
| Can I score from here? | `brain/ShotPlanner.java` | Calculates the ball's flight, with air drag and the robot's own movement: direction, launcher speed, and the **chance** it goes in |
| Aim and fire | `brain/AutoLauncher.java` | Only feeds when the chance is good, the aim is right, the wheel is at speed and the HIVE is not tipping |
| What next? | `brain/Brain.java` | Tries **every** order of launching, collecting and parking that fits in the time left, and picks the most points |
| Drive | `brain/Navigator.java` | As fast as the wheels can go, and around the HIVE frame |

### What the simulator says
**Simulated** matches with small random errors (crooked start, uneven shots, a slightly wrong camera angle). The real robot will do worse until it is tuned.

| | StarterBot | With the turret |
|---|---|---|
| Auto | 46.5 points on average (80 matches) | 48 points (40 matches), the most one robot can reach |
| TeleOp, driver only uses the left stick, then B to PARK | 5.2 TIPS (6 matches) | 5.5 to 5.8 TIPS (12 matches) |
| Auto without a camera | 1.5 TIPS | not tried |
| Auto with a blocked turret | | still 48: the robot turns itself to aim |

Known weak spot: with no ball sensor, a ball that missed can roll in front of the intake and become a 5th ball.

---

## 6. Wiring and robot configuration

**The names must match exactly**, capital letters too. The ports are our agreement with the building team, so that everyone wires the same way. The code itself only looks at the names.

One line in `RobotConfig.java` says which robot it is:
```java
public static boolean HAS_TURRET = false;   // true when the turret is on the robot and wired
```

### The turret robot (`HAS_TURRET = true`)
8 of 8 motors and 2 of 8 servos.

| Hub | Port | Device | Config name | Type in Configure Robot |
|---|---|---|---|---|
| Control Hub | Motor 0 | Front left wheel | `frontLeft` | goBILDA 5203 motor |
| Control Hub | Motor 1 | Back left wheel | `backLeft` | goBILDA 5203 motor |
| Control Hub | Motor 2 | Front right wheel | `frontRight` | goBILDA 5203 motor |
| Control Hub | Motor 3 | Back right wheel | `backRight` | goBILDA 5203 motor |
| Expansion Hub | Motor 0 | Intake | `intake` | goBILDA 5203 motor |
| Expansion Hub | Motor 1 | Feeder: pushes balls up through the turret | `feeder` | goBILDA 5203 motor |
| Expansion Hub | Motor 2 | Launcher flywheel | `launcher` | goBILDA 5203 motor |
| Expansion Hub | Motor 3 | Turret | `turret` | goBILDA 5203 motor |
| Control Hub | Servo 0 | Launcher hood | `hoodServo` | Servo |
| Control Hub | Servo 1 | Flower arm | `flowerArm` | Servo |
| Control Hub | Digital 0-1 | Turret limit switch | `turretLimit` | REV Touch Sensor, or Digital Device |
| Control Hub | I2C 0 | Ball sensor (optional, not ordered for now) | `ballSensor` | REV Color/Range Sensor |
| Control Hub | I2C 1 | Pinpoint + 2 pods | `pinpoint` | goBILDA Pinpoint Odometry Computer |
| Control Hub | USB | Limelight, on the turret | `limelight` | Limelight3A |
| Control Hub | built in | Gyro | `imu` | already there |

> **The limit switch and "Digital 0":** each digital plug has two numbers. A **REV Touch Sensor** with its normal cable uses the **second** one, so in the 0-1 plug it must be set up on port **1**, not 0 ([FTC docs](https://ftc-docs.firstinspires.org/hardware_and_software_configuration/connecting_devices/connecting_touch/connecting-touch.html)). With another switch, try 0 first. Test 13 shows PRESSED when it is right.

### The StarterBot (`HAS_TURRET = false`, the setting now)
The wheels, `pinpoint`, `limelight`, `imu`, `intake` and `launcher` are the same names. Instead of the feeder motor, turret, hood, arm and switch, it has:

| Hub | Port | Device | Config name | Type in Configure Robot |
|---|---|---|---|---|
| Control Hub | Servo 0 | Windmill feeder | `windmillServo` | Continuous Rotation Servo |
| Control Hub | Servo 1 | Left intake servo | `leftIntake` | Continuous Rotation Servo |
| Control Hub | Servo 2 | Right intake servo | `rightIntake` | Continuous Rotation Servo |

On our StarterBot the launcher was on Expansion Hub motor 0 and the intake on motor 1. **The turret robot swaps things around** (intake 0, feeder 1, launcher 2, turret 3). When you move the cables, change the configuration too.

### Wiring tips
- **Encoder cables:** each motor's encoder cable goes into the encoder port **right next to that motor's power port**. The turret needs its encoder: without it, it doesn't know where it points.
- **Continuous servos** (StarterBot) must be set to continuous mode with the goBILDA Servo Programmer. Otherwise they only turn part way.
- **Expansion Hub:** connect it to the Control Hub with the RS485 cable, and give it its own power from the Control Hub.
- **Turret wires:** leave enough slack for ±170° and keep them away from the gears.
- **Weight:** battery and both hubs low, along the side or rear rails.
- **Pods:** the forward pod goes in the Pinpoint's **X** port, the sideways pod in its **Y** port.
- Something missing? The code still runs without it, and the screen says **"NOT FOUND in config: ..."**. Only the 4 wheels and the gyro are required.

### Making the configuration (Driver Station)
1. Open the menu (⋮), choose **Configure Robot**, then **New**.
2. Add every device from the table, with the **exact** name.
3. Save it and activate it.
4. Rule R705: the Control Hub must be named `39734-RC` and the Driver Station `39734-DS`.

---

## 7. The turret

The turret turns the launcher **and the camera** without turning the robot. The driver can keep driving in any direction while it stays pointed at the raised CELL.

**Status: mock code.** It works in the simulator, but the turret isn't built yet, so its numbers are guesses. It is switched off (`HAS_TURRET = false`).

### How it works
```
where is the robot?  ->  which way is the CELL?  ->  turret angle = that way - the way the robot faces
   (odometry)              (ShotPlanner)                    (AutoLauncher)
                                                                  |
                                      motor power, 50 times a second, never past the limits
                                                            (Turret.java)
```
- **Angles** are degrees from the middle of its travel, counter-clockwise = +. It goes from -170 to +170 and **never all the way around**, because that would twist the wires.
- **CELL in the 20° it can't reach?** The robot turns a little to help.
- **The robot turns?** The turret turns the other way just as fast, so it keeps pointing at the CELL.
- **Blocked or unplugged?** It switches off, says so on the screen, and the robot turns itself to aim. Auto still works.

### Before every match: tell it where it points
The motor only counts how far it turned, not where it started.
1. After switching the robot on, run **Test 13** and **hold A**. It turns slowly to the limit switch and touches it twice. The hub remembers this until it is switched off.
2. No time? Point the turret at its middle mark by hand **before INIT**. This is less exact, so it keeps 10° away from its limits.

### First time the turret is on the robot
Set `HAS_TURRET = true`, put the robot on a box, and run **Test 13: Turret**:
1. Press the switch with a finger. The screen says PRESSED only while you press it.
2. Right stick to the left: it turns **left**, and the angle goes **up**. Otherwise flip `REVERSE_TURRET`.
3. Turn it exactly a quarter by hand. The screen says 90. Otherwise `TURRET_MOTOR_TICKS_PER_REV` or `TURRET_GEAR_RATIO` is wrong.
4. Hold A, then hold B. It stops exactly at its mark. Otherwise change `TURRET_SWITCH_DEG` by the difference.
5. Dpad left / right: fast, and no shaking. Otherwise lower `TURRET_KP`.

Then find the hood and arm positions with **Test 14**, and tune the shots with **Test 12**. The hood and the arm don't move until both of their positions are measured.

### Questions for the building team
| Question | Why it matters | In the code now |
|---|---|---|
| **Is the hood angle (20° to 44°) measured from level, or from straight up?** | **From level, we can't score.** The CELL is 53 in high. At 20° and 32° the ball never gets there from any spot the robot can use. At 44° it needs about 71 to 75 in of distance, and the wall stops us at 63. We need a ball that leaves **46° to 70° up from level**. That is the same as 20° to 44° from straight up | `LAUNCH_ANGLE_DEG = 60`, up from level |
| Which motor turns the turret? | The angle is wrong with the wrong number | goBILDA 312 rpm, 537.7 ticks |
| At which end is the limit switch, and at how many degrees? | It must be a bit past 170, but before the bump stop | Clockwise end, -175° |
| Is the turret in the exact middle of the robot? | Every shot is off by the difference | Yes (`TURRET_FORWARD_IN = 0`) |
| Is the camera on the turret tilted up about 40°? | The HIVE tags are above it. Level, it can't see them | 40° |
| When should the flower arm go out, and does Auto need it? | Now only the operator moves it (Y) | Not used in Auto |

---

## 8. How the code is organized

Every program does the same thing about 50 times a second: read the sensors, work out where the robot is, decide, and set the motors.

```
TeamCode/src/main/java/org/firstinspires/ftc/teamcode/
│
├── Robot.java               ← the whole robot. Every program makes one
│
├── config/                  ← CHANGE NUMBERS HERE, not in the other files
│   ├── RobotConfig.java     ← THE settings file: names, directions, speeds, sizes, HAS_TURRET
│   ├── Field.java           ← sizes and places from the official field drawings
│   └── FieldPoses.java      ← where Auto starts, collects and parks
│
├── subsystems/              ← one file per part of the robot
│   ├── MecanumDrive.java    ← the 4 wheels
│   ├── Intake.java          ← intake motor (+ 2 servos on the StarterBot)
│   ├── Launcher.java        ← flywheel, feeder and hood
│   ├── Turret.java          ← the turret: angle, limits, homing, jams
│   └── FlowerArm.java       ← the flower arm servo
│
├── brain/                   ← the autopilot (see section 5)
│   ├── Autopilot.java       ← ties these together
│   ├── Brain.java           ← what to do next
│   ├── HiveTracker.java     ← which CELL is up
│   ├── ShotPlanner.java     ← how to hit it
│   ├── AutoLauncher.java    ← aim (with the turret, or the whole robot) and launch
│   └── Navigator.java       ← fast driving
│
├── odometry/                ← where is the robot on the field?
├── vision/                  ← the Limelight: HIVE tags and the pollen finder
├── control/                 ← the math that decides motor power
├── auto/                    ← the building blocks of Auto, and the choices during INIT
├── dashboard/               ← the live page on the laptop
│
├── opmodes/                 ← the match programs
│   ├── AutoRed / AutoBlue       (both run BioBuzzAuto.java: start reading at runAuto())
│   ├── AutoSimpleLeave          (the backup Auto)
│   └── TeleOpRed / TeleOpBlue   (both run BioBuzzTeleOp.java)
│
├── tests/                   ← one test program per robot part (see section 3)
└── util/                    ← small helpers

TeamCode/src/main/assets/dashboard.html  ← the dashboard page itself
TeamCode/src/test/           ← the simulator (runs on a laptop)
limelight/model/             ← the pollen-detecting neural network to upload to the Limelight
```

### Write your own test program
Copy `tests/Test05Intake.java`, change the name, and write two things: `help()` (what the screen says before START) and `testLoop()` (what to do, over and over). Everything switches off by itself at STOP.

### Writing your own Auto
An Auto is a list of steps, and each step waits until it is finished:
```java
auto.launchFrom(spot, 4);                     // drive there while aiming, launch 4
auto.collectFrom(flower, 4);                  // line up, intake on, room for 4
auto.fastDrive("PARK", pilot.brain.park(), 5); // time limit in seconds
```
You normally don't need to: change `FieldPoses.java`, or choose the options during INIT.

### Odometry, in plain words
- Two small free-spinning wheels (**pods**) touch the floor. One measures forward, one measures sideways. Each counts **ticks** as it turns.
- The **Pinpoint** computer adds up the ticks together with its gyro, and tells the code the robot's position: x, y and heading.
- **Backup:** if the Pinpoint is missing or its cable falls out, the code switches to the drive motors' ticks in the same loop. On the 312 rpm motor, 537.7 ticks is one full wheel turn, which is 13 inches of travel.

### Field coordinates (used in `FieldPoses.java`)
- Measured in inches from the **center of the field**.
- **x** goes to the right as seen from the audience. Red's half is negative, blue's is positive.
- **y** goes away from the audience.
- Heading **0°** faces +x. Turning counter-clockwise is positive.
- Positions are written for **red only**. Blue's are worked out automatically.

---

## 9. The dashboard and the camera

### Watch the robot live on a laptop
1. Join the hub's Wi-Fi (`39734-RC`). The laptop has no internet while it is on this Wi-Fi.
2. Open **`http://192.168.43.1:8080/dashboard`**.
3. Start any program on the Driver Hub.

You see the robot and its path on a field map, the camera, speed, heading, launcher rpm, wheel power and ticks, odometry status, battery, and a list of what happened. **Save as CSV** keeps the numbers.

**To move the robot from the laptop,** start **Test 11: Dashboard Control**, then tick **Turn on** in the page. You can drive (W A S D, Q and E turn), run the intake and launcher, aim at the HIVE, chase POLLEN, or click the map and hold **Drive there**.
- **Buttons grey?** Press INIT **and then START (▶)** on the Driver Hub.
- First tell it where it is: click its spot on the map, then press **Robot is here**.
- Moving is **hold to run**. Let go, close the page or lose the Wi-Fi, and the robot stops in under half a second. It never starts again by itself.
- Somebody must stand at the Driver Hub, ready to press **STOP**. The page can't replace that.
- In every other program, the page can only watch.
- **Practice only.** In a match, only the Driver Station may be connected to the robot, so close the page and leave the hub's Wi-Fi.

**Parts missing?** The **Parts** box says what to change in *Configure Robot* for each one (not added, wrong type, or wrong name). Skip parts that aren't built yet.

**Colors:** under the video, the page names the color inside the circle and the main colors in the picture. This is to check the camera by eye. The robot itself finds POLLEN with the detector in pipeline 2. Dark picture? Colors read as black or brown, so raise the exposure for the test.

**Camera picture:** in Test 11, pick **Color** (pipeline 9) or **AprilTags** (pipeline 0, black and white) under the video. The robot chooses the pipeline, so a choice made on the Limelight's own page is replaced when a program starts. *Aim at HIVE* and *Chase POLLEN* are paused in Color. Too dark? Use **Brightness**.

**Ball test:** in Test 11 (INIT is enough), turn on the switch under the video and hold up a ball. It picks the **Color** picture for you. Pick its color, or **Any bright color**. The page draws a green circle around it and says what color it is and where. Not found? Put the ball in the white circle and press **Learn color in circle**. It only looks and never moves the robot, and it works in INIT too. It doesn't test the pollen detector in the Limelight (use Test 07 for that).

**No video?** The black box says why. The Limelight needs about 20 seconds to start after it gets power. *Configure Robot* shows an address like `172.29.0.29`: that is the hub's end of the cable, and it's fine. The camera itself is at `172.29.0.1`, and the page asks it for video on port 5800 (`CAMERA_VIDEO_PORT`).

**Limelight setup (once):** plug it into a laptop and open `http://limelight.local:5801`.
- **Pipeline 0:** AprilTag, family 36h11.
- **Pipeline 2:** Neural Detector. Upload the 2 files from `limelight/model/`. CPU runtime, confidence 0.3, **exposure 2000**, gain 15.
- Mount it on the robot facing the **back** (the launcher side) and tilted **up about 40°**, because the HIVE tags are on the **bottom** of the CELLs. Mounted another way? Change `CAMERA_FACES_BACK`, `CAMERA_TILT_DEG`, `CAMERA_HEIGHT_IN` and `CAMERA_FORWARD_IN`.

With the turret, the camera is on the turret and looks where the launcher points. Then `CAMERA_FACES_BACK` and `CAMERA_FORWARD_IN` are not used, but `TURRET_CAMERA_FORWARD_IN` is.

---

## 10. When something goes wrong

| Problem | Likely cause | Fix |
|---|---|---|
| `Unable to find a hardware device with name "..."` | The program wants a device that isn't in the active robot configuration | Read the name in quotes. On the Driver Station: ⋮ → Configure Robot → add or rename that device, Save, Activate |
| `No front left drive motor. ...` | None of the motor names look like that wheel | The message lists the names it did find. Rename the right one (`frontLeft`, `left_front_drive`, `FL` and similar all work) |
| "Pinpoint ... FAILED, using wheel encoders" | A pod or Pinpoint cable came loose | Check the cables, then restart the program |
| "NOT FOUND in config: ..." on the screen | A name in the configuration doesn't match | Fix the name on the Driver Station, or in `RobotConfig.java` |
| Robot spins when you push forward | A drive motor is reversed | Run **Test 02** and flip that wheel's `REVERSE_...` |
| Strafing goes diagonal | The front and back motors are swapped | Swap the names, or swap the cables |
| Odometry says it moved but it didn't (or the opposite) | Encoder cable in the wrong port | Each encoder goes next to its own motor's port |
| Launcher speed jumps around / "READY" never shows | Launcher encoder cable not plugged in, or in the wrong port | Check the cable. The speed should hold steady in telemetry |
| Windmill or intake servo only moves a little | Servo is in standard mode | Set it to continuous mode with the goBILDA Servo Programmer |
| Shots land short late in the day | Battery is low | Swap in the spare battery. During a match: gamepad 2 dpad up |
| The autopilot aims at the wrong CELL | It missed a TIP | Driver dpad left, or operator X |
| Everything it does is shifted to one side | It started in the wrong spot, or a wheel slipped | Start exactly on the spot. In a match: X (autopilot off) |
| It drives past its target or the wheels slip | Too fast for the floor | Lower `TOP_SPEED`, `SPEED_UP` and `SLOW_DOWN` |
| Pollen chase turns *away* from the ball | Camera is mounted upside down | Set `CAMERA_UPSIDE_DOWN = true` |
| "Hive tags seen: none" | Camera can't see under the CELL | Tilt the camera up more. Check pipeline 0 is AprilTag |
| Field-centric driving feels rotated | Heading is off | Point the robot straight away from you and press **Back** |
| Robot dies mid-match | Static shock (ESD) or a loose battery cable | Grounding strap, and secure the battery connector |
| "Turret: STOPPED: blocked at ..." | Something is in the gears, or the motor's encoder cable is loose | Look at the gears first. Then hold Back on gamepad 2 to home it. Until then the robot turns itself to aim |
| "Turret: STOPPED: the limit switch is always pressed" | The switch is wired to the wrong pin, or set up as the wrong type | See the switch note in [Wiring](#6-wiring-and-robot-configuration) |
| The turret aims a few degrees off, always the same way | It was not at its mark at INIT | Run Test 13 and hold A to home it |
| `./gradlew` says it can't find Java | Your computer has no Java of its own | Use the one inside Android Studio, see [Set up your computer](#1-set-up-your-computer) |

---

## 11. Rules, practice and credits

### Game rules the code follows
- **G402:** in Auto, every drive stays on our side of the center line.
- **G407 (4 balls at most):** in Auto, it only collects what it has room for. With a ball sensor, the intake stops at 4. **Without one, the drivers have to count in TeleOp** (hold the left bumper at 4), and a stray ball can fool it in Auto.
- **G304:** Auto starts touching the wall with exactly 4 POLLEN.
- **G403:** the robot stops completely at the end of Auto.
- **G417:** it only launches at the **upward** CELL, and stops while the HIVE is tipping.
- **R702 / R704:** it uses only the Limelight 3A camera, with no video streaming, and doesn't use FTC Dashboard (banned during matches).

### Practice before the robot is ready
- **[DSIM](https://www.playdsim.com/biobuzz)** is an online BIOBUZZ driving simulator. Set it up like our robot so drivers can learn the field.
- **The manual:** [BIOBUZZ Competition Manual](https://ftc-resources.firstinspires.org/ftc/game/cm-html). The scoring table is in section 10.5, and the robot rules are in section 12.

### Credits
- The **pollen camera model, the pile-picking logic and the Limelight settings** come from [biobuzz-pollen-vision](https://github.com/SASApantheon5193/biobuzz-pollen-vision) by FTC Teams 5193 and 10653 (MIT License, see `LICENSE-pollen-vision`).
- That model was trained on the Roboflow datasets *Biobuzz Pollen* (Junipers Workspace) and *FTC BIOBUZZ Grounded Game Pieces* (Calins Workspace), both CC BY 4.0.
- The **launcher names and settings** match goBILDA's [StarterBot with Mecanum Wheels](https://www.gobilda.com/ftc-starterbot-with-mecanum-wheels-resource-guide-2026-2027/) example code.
- **Facts and measurements** (no code) for the launcher and strategy came from the [goBILDA StarterBot guide](https://www.gobilda.com/ftc-starterbot-with-mecanum-wheels-resource-guide-2026-2027/), [Crossbotics' StarterBot notes](https://github.com/crossbotics/ftc-helper-lib/blob/main/docs/guides/starter-bots.md), [Team 38063](https://github.com/XrxcGH/FTC_2026_2027_Team38063), [biobuzz-shooter](https://github.com/kleongf/biobuzz-shooter), [biobuzz-robot-2026](https://github.com/LILRINO71/biobuzz-robot-2026) and [hive-shot-planner](https://github.com/Raptoria25068/hive-shot-planner).
- The **project template** is the official [FtcRobotController](https://github.com/FIRST-Tech-Challenge/FtcRobotController) v12.0 (`README-FTC-SDK.md`).

---

Author: [Aarav Shah](https://github.com/aarav-shah2010) (`aarav-shah2010`)
