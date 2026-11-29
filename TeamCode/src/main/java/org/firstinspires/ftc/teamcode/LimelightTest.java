package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;

@Autonomous(name = "Limelight Test")
public class LimelightTest extends LinearOpMode {

    private Limelight limelight;


    @Override
    public void runOpMode() {
        limelight = new Limelight(this);

        // 1. Hardware map BOTH the Limelight and the turret servo
        limelight.hardwareMapLimelight("limelight", 8);

        telemetry.addData("Status", "Initialized. Turret centered.");
        telemetry.update();

        waitForStart();

        while (opModeIsActive()) {
            limelight.addTelemetry();
            telemetry.update();
        }
    }
}
