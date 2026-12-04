/*
Shoot, collect balls on our side, go to other
side, and shoot into hive with those balls, and
park in parking spot

*/


package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;

@Autonomous
public class AutoRoute1New extends LinearOpMode {

    Movement drive;
    Intake intake;
    Shooter shooter;

    // TODO: Tune these values for the flower on the opposite side of your starting side
    private static final double DRIVE_POWER = 0.5;
    private static final double TURN_POWER = 0.5;
    private static final double TURN_TIMEOUT_S = 3.0;
    private static final double INTAKE_POWER = 1.0;

    private static final double TURN_TO_OPPOSITE_FLOWER_DEG = 90.0; // TODO (+ clockwise, - counter-clockwise per turnDegreesIMU)
    private static final double CROSS_TO_FLOWER_STRAIGHT_IN = 48.0; // TODO: distance across field toward opposite-side flower
    private static final double CROSS_TO_FLOWER_STRAFE_IN = 0.0;   // TODO (+ right, - left)
    private static final double FLOWER_SWEEP_IN = 12.0;            // TODO: forward push into flower while intaking

    private static final double SHOOTER_SPINUP_TIMEOUT_S = 3.0;
    private static final double GATE_OPEN_DURATION_S = 2.0;

    @Override
    public void runOpMode() {
        // Initialize all mechanism classes
        drive = new Movement(this);
        intake = new Intake(this);
        shooter = new Shooter(this);

        // Hardware mapping
        drive.hardwareMapMotors("motor_front_left", "motor_back_left", "motor_front_right", "motor_back_right");
        intake.hardwareMapMotor("motor_intake");
        shooter.hardwareMapShooters("motor_shooter");
        shooter.hardwareMapServo("servo_intake");

        waitForStart();

        if (opModeIsActive()) {
            path1();
        }
    }

    public void path1() {
        shooter.waitUntilAtSpeed(3.0);
        intake.setPower(1);
        shooter.servoForSeconds(GATE_OPEN_DURATION_S);
        drive.driveStraightInches(0.5, 12);
        drive.strafeInches(0.5, -70);
        drive.strafeInches(0.1, -2);
        drive.driveStraightInches(0.5, -15);
        drive.driveStraightInches(0.5, 15);
        drive.strafeInches(0.5, 15);
        drive.driveStraightInches(0.5, 93);
        drive.turnDegreesIMU(TURN_POWER, -TURN_TO_OPPOSITE_FLOWER_DEG, TURN_TIMEOUT_S);
        drive.driveStraightInches(0.5, -37);
        drive.turnDegreesIMU(TURN_POWER, -TURN_TO_OPPOSITE_FLOWER_DEG, TURN_TIMEOUT_S);
        drive.driveStraightInches(0.5, -30);
        shooter.waitUntilAtSpeed(3.0);
        shooter.servoForSeconds(GATE_OPEN_DURATION_S);
        drive.driveStraightInches(0.5, 24);
        drive.strafeInches(0.5, 55);

    }

}