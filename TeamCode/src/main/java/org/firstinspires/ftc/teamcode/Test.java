/* GO TO http://limelight.local:5801/ AND
ONLY MAKE IT SEARCH FOR ONE APRIL TAG ON THE RIGHT
HIVE, MAKE IT IDEALLY ONE IN THE MIDDLE SO THE TURRET
CAN AIM TOWARDS THE MIDDLE THE ENTIRE TIME
IF U DON'T DO THIS I WILL RAPE ABHI
 */


package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

@Autonomous
public class Test extends LinearOpMode {

    Movement drive;
    Intake intake;
    Shooter shooter;
    Limelight limelight;

    // Tune these for your physical turret direction, step size, and alignment tolerance
    private static final double TX_TOLERANCE_DEG = 1.0;
    private static final double TURRET_STEP_DEG = 1.0;
    private static final double TURRET_DIRECTION = -1.0; // flip to +1.0 if positive tx needs positive turret step
    private static final double ALIGN_TIMEOUT_SEC = 4.0;

    @Override
    public void runOpMode() {
        drive = new Movement(this);
        intake = new Intake(this);
        shooter = new Shooter(this);
        limelight = new Limelight(this);

        drive.hardwareMapMotors("motor_front_left", "motor_back_left", "motor_front_right", "motor_back_right");
        intake.hardwareMapMotor("motor_intake");
        shooter.hardwareMapShooters("motor_shooter");
        shooter.hardwareMapGate("servo_intake");
        shooter.hardwareMapTurret("servo_turret");

        // Pipeline 8 is AprilTags in your Limelight class
        limelight.hardwareMapLimelight("limelight", 8);

        waitForStart();

        if (opModeIsActive()) {
            alignTurretToAprilTagZero();
        }
    }

    public void alignTurretToAprilTagZero() {
        ElapsedTime timer = new ElapsedTime();
        timer.reset();

        while (opModeIsActive() && timer.seconds() < ALIGN_TIMEOUT_SEC) {
            if (limelight.isTargetValid()) {
                double tx = limelight.getTx();

                if (Math.abs(tx) <= TX_TOLERANCE_DEG) {
                    telemetry.addData("Turret", "Aligned at tx=%.2f deg (%.1f deg)", tx, shooter.getTurretAngleDegrees());
                    telemetry.update();
                    break;
                }

                // Move toward tx = 0 using your single-parameter moveTurret(speed) method
                double directionSign = Math.signum(tx) * TURRET_DIRECTION;
                shooter.moveTurret(directionSign * TURRET_STEP_DEG);

                telemetry.addData("Status", "Tracking AprilTag");
                telemetry.addData("Turret Angle", "%.1f deg", shooter.getTurretAngleDegrees());
            } else {
                telemetry.addData("Status", "Waiting for valid AprilTag target...");
            }

            limelight.addTelemetry();
            telemetry.update();
            idle();
        }
    }
}

