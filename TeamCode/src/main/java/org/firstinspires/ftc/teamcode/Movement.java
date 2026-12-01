package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

public class Movement {
    private DcMotor motor_front_left, motor_front_right, motor_back_left, motor_back_right;

    // Switch all these values to ones on the motor
    private final double TICKS_PER_REV = 537.7;     // Adjust for your specific motor (e.g., GoBILDA 19.2:1)
    private final double GEAR_RATIO = 1.0;          // 1.0 if wheels are mounted directly to the motor shaft
    private final double WHEEL_DIAMETER_INCHES = 4.094;
    private final double TRACK_WIDTH_INCHES = 16.2;
    private final double WHEELBASE_INCHES = 14.0;     // front-to-back wheel distance
    private final double TURN_CALIBRATION = 1.0;      // tune: commanded / actual after a 360 deg test

    private final double COUNTS_PER_INCH_STRAIGHT = (TICKS_PER_REV * GEAR_RATIO) / (WHEEL_DIAMETER_INCHES * Math.PI);

    // Mecanum wheels slip more during sideways movement.
    // This multiplier accounts for traction loss (typically 1.10 to 1.20).
    private final double STRAFE_SLIP_MULTIPLIER = 1.15;

    // Conversion for strafing sideways
    private final double COUNTS_PER_INCH_STRAFE = COUNTS_PER_INCH_STRAIGHT * STRAFE_SLIP_MULTIPLIER;

    // Odometry pose state (field coordinates in inches, heading in radians)
    private double xInches = 0.0;
    private double yInches = 0.0;
    private double headingRad = 0.0;
    private double headingOffsetRad = 0.0;

    private int prevFL = 0;
    private int prevFR = 0;
    private int prevBL = 0;
    private int prevBR = 0;
    private boolean odometryInitialized = false;

    public LinearOpMode opMode;
    private IMU imu;
    private ElapsedTime runtime = new ElapsedTime();

    public Movement(LinearOpMode opMode) {
        this.opMode = opMode;
    }

    public void hardwareMapMotors(String frontLeft, String backLeft, String frontRight, String backRight) {
        motor_front_left = opMode.hardwareMap.get(DcMotor.class, frontLeft);
        motor_back_left = opMode.hardwareMap.get(DcMotor.class, backLeft);
        motor_front_right = opMode.hardwareMap.get(DcMotor.class, frontRight);
        motor_back_right = opMode.hardwareMap.get(DcMotor.class, backRight);

        // Left-side motors are forward and right-side motors are reversed on this robot.
        motor_front_left.setDirection(DcMotor.Direction.FORWARD);
        motor_back_left.setDirection(DcMotor.Direction.FORWARD);
        motor_front_right.setDirection(DcMotor.Direction.REVERSE);
        motor_back_right.setDirection(DcMotor.Direction.REVERSE);

        // Brake mode stops coasting/shimmying when motor power is set to 0
        motor_front_left.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        motor_back_left.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        motor_front_right.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        motor_back_right.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        // IMU for turnDegreesIMU and odometry heading. Set LOGO/USB to how the hub is actually mounted.
        imu = opMode.hardwareMap.get(IMU.class, "imu");
        imu.initialize(new IMU.Parameters(new RevHubOrientationOnRobot(
                RevHubOrientationOnRobot.LogoFacingDirection.UP,
                RevHubOrientationOnRobot.UsbFacingDirection.FORWARD)));
    }

    /**
     * Initializes or resets the odometry pose (x, y in inches, heading in degrees).
     */
    public void setPose(double xInches, double yInches, double headingDegrees) {
        this.xInches = xInches;
        this.yInches = yInches;
        double targetHeadingRad = Math.toRadians(headingDegrees);
        double rawYawRad = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.RADIANS);
        this.headingOffsetRad = AngleUnit.normalizeRadians(targetHeadingRad - rawYawRad);
        this.headingRad = targetHeadingRad;

        prevFL = motor_front_left.getCurrentPosition();
        prevFR = motor_front_right.getCurrentPosition();
        prevBL = motor_back_left.getCurrentPosition();
        prevBR = motor_back_right.getCurrentPosition();
        odometryInitialized = true;
    }

    /**
     * Syncs previous encoder baselines without changing (x, y, heading).
     * Call this right after resetting encoders or changing run modes if needed.
     */
    public void syncOdometryEncoders() {
        prevFL = motor_front_left.getCurrentPosition();
        prevFR = motor_front_right.getCurrentPosition();
        prevBL = motor_back_left.getCurrentPosition();
        prevBR = motor_back_right.getCurrentPosition();
        odometryInitialized = true;
    }

    /**
     * Updates robot (x, y, heading) from wheel encoder deltas and IMU yaw.
     * Call this every loop iteration while moving.
     */
    public void updateOdometry() {
        if (!odometryInitialized) {
            setPose(xInches, yInches, Math.toDegrees(headingRad));
            return;
        }

        int currFL = motor_front_left.getCurrentPosition();
        int currFR = motor_front_right.getCurrentPosition();
        int currBL = motor_back_left.getCurrentPosition();
        int currBR = motor_back_right.getCurrentPosition();

        int dFL = currFL - prevFL;
        int dFR = currFR - prevFR;
        int dBL = currBL - prevBL;
        int dBR = currBR - prevBR;

        prevFL = currFL;
        prevFR = currFR;
        prevBL = currBL;
        prevBR = currBR;

        // Robot-local displacement in inches (mecanum inverse-ish average)
        double dForwardInches = ((dFL + dFR + dBL + dBR) / 4.0) / COUNTS_PER_INCH_STRAIGHT;
        double dStrafeInches = ((dFL - dFR - dBL + dBR) / 4.0) / COUNTS_PER_INCH_STRAFE;

        double rawYawRad = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.RADIANS);
        double newHeadingRad = AngleUnit.normalizeRadians(rawYawRad + headingOffsetRad);
        double avgHeadingRad = AngleUnit.normalizeRadians(headingRad + AngleUnit.normalizeRadians(newHeadingRad - headingRad) * 0.5);

        // Rotate robot-frame (forward, strafe) into field-frame (x, y)
        double cosH = Math.cos(avgHeadingRad);
        double sinH = Math.sin(avgHeadingRad);

        xInches += dForwardInches * cosH - dStrafeInches * sinH;
        yInches += dForwardInches * sinH + dStrafeInches * cosH;
        headingRad = newHeadingRad;
    }

    public double getXInches() {
        return xInches;
    }

    public double getYInches() {
        return yInches;
    }

    public double getHeadingDegrees() {
        return Math.toDegrees(headingRad);
    }

    public void telemetryOdometry() {
        opMode.telemetry.addData("Odo X (in)", "%.2f", xInches);
        opMode.telemetry.addData("Odo Y (in)", "%.2f", yInches);
        opMode.telemetry.addData("Odo Heading (deg)", "%.1f", getHeadingDegrees());
    }

    public void straight(double power) {
        motor_front_left.setPower(power);
        motor_back_left.setPower(power);
        motor_front_right.setPower(power);
        motor_back_right.setPower(power);
    }

    public void stop() {
        motor_front_left.setPower(0);
        motor_back_left.setPower(0);
        motor_front_right.setPower(0);
        motor_back_right.setPower(0);
    }

    public void straightForSeconds(double power, double seconds) {
        runtime.reset();
        while (opMode.opModeIsActive() && runtime.seconds() < seconds) {
            straight(power);
            updateOdometry();
            opMode.telemetry.addData("Moving forward for:", "%.2f seconds", runtime.seconds());
            telemetryOdometry();
            opMode.telemetry.update();
        }
        stop();
    }

    /**
     * @param power negative power moves robot left, and vice versa
     */
    public void strafe(double power) {
        motor_front_left.setPower(power);
        motor_back_left.setPower(-power);
        motor_front_right.setPower(-power);
        motor_back_right.setPower(power);
    }

    /**
     * @param power negative power moves robot left, and vice versa
     */
    public void strafeForSeconds(double power, double seconds) {
        runtime.reset();
        while (opMode.opModeIsActive() && runtime.seconds() < seconds) {
            strafe(power);
            updateOdometry();
            opMode.telemetry.addData("Strafing for:", "%.2f seconds", runtime.seconds());
            telemetryOdometry();
            opMode.telemetry.update();
        }
        stop();
    }

    public void turn(double power) {
        motor_front_left.setPower(power);
        motor_back_left.setPower(power);
        motor_front_right.setPower(-power);
        motor_back_right.setPower(-power);
    }

    public void turnForSeconds(double power, double seconds) {
        runtime.reset();
        while (opMode.opModeIsActive() && runtime.seconds() < seconds) {
            turn(power);
            updateOdometry();
            opMode.telemetry.addData("Turning for:", "%.2f seconds", runtime.seconds());
            telemetryOdometry();
            opMode.telemetry.update();
        }
        stop();
    }

    public void setEncoderMode(String mode) {
        switch (mode.toUpperCase()) {
            case "RUN_TO_POSITION":
                motor_front_right.setMode(DcMotor.RunMode.RUN_TO_POSITION);
                motor_front_left.setMode(DcMotor.RunMode.RUN_TO_POSITION);
                motor_back_right.setMode(DcMotor.RunMode.RUN_TO_POSITION);
                motor_back_left.setMode(DcMotor.RunMode.RUN_TO_POSITION);
                break;
            case "RUN_USING_ENCODER":
                motor_front_right.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
                motor_front_left.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
                motor_back_right.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
                motor_back_left.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
                break;
            case "STOP_AND_RESET_ENCODER":
                motor_front_right.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
                motor_front_left.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
                motor_back_right.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
                motor_back_left.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
                break;
            case "RUN_WITHOUT_ENCODER":
                motor_front_right.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
                motor_front_left.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
                motor_back_right.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
                motor_back_left.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
                break;
            default:
                opMode.telemetry.addData("NOT A PARAMETER", 0);
                opMode.telemetry.update();
                break;
        }
    }

    public void driveForwardTicks(int ticks, double power) {
        updateOdometry();
        setEncoderMode("STOP_AND_RESET_ENCODER");
        syncOdometryEncoders();

        motor_front_right.setTargetPosition(ticks);
        motor_front_left.setTargetPosition(ticks);
        motor_back_right.setTargetPosition(ticks);
        motor_back_left.setTargetPosition(ticks);

        setEncoderMode("RUN_TO_POSITION");

        motor_front_right.setPower(power);
        motor_front_left.setPower(power);
        motor_back_right.setPower(power);
        motor_back_left.setPower(power);

        while (opMode.opModeIsActive() && (motor_front_left.isBusy() && motor_front_right.isBusy())) {
            updateOdometry();
            opMode.telemetry.addData("Driving to target ticks", ticks);
            telemetryOdometry();
            opMode.telemetry.update();
        }

        stop();
        updateOdometry();
    }

    public void driveStraightInches(double power, double inches) {
        updateOdometry();
        int targetTicks = (int) (Math.round(inches * COUNTS_PER_INCH_STRAIGHT));

        setEncoderMode("STOP_AND_RESET_ENCODER");
        syncOdometryEncoders();

        motor_front_right.setTargetPosition(targetTicks);
        motor_front_left.setTargetPosition(targetTicks);
        motor_back_right.setTargetPosition(targetTicks);
        motor_back_left.setTargetPosition(targetTicks);

        setEncoderMode("RUN_TO_POSITION");

        motor_front_right.setPower(power);
        motor_front_left.setPower(power);
        motor_back_right.setPower(power);
        motor_back_left.setPower(power);

        while (opMode.opModeIsActive() &&
                (motor_front_left.isBusy() && motor_front_right.isBusy() &&
                        motor_back_left.isBusy() && motor_back_right.isBusy())) {

            updateOdometry();
            opMode.telemetry.addData("Target Inches", inches);
            opMode.telemetry.addData("Current FL Ticks", motor_front_left.getCurrentPosition());
            opMode.telemetry.addData("Target Ticks", targetTicks);
            telemetryOdometry();
            opMode.telemetry.update();
        }

        stop();
        updateOdometry();
        setEncoderMode("RUN_USING_ENCODER");
        syncOdometryEncoders();
    }

    public void turnDegrees(double power, double degrees) {
        if (opMode.opModeIsActive()) {
            updateOdometry();
            double turnRadius = (TRACK_WIDTH_INCHES + WHEELBASE_INCHES) / 2.0;
            double targetInches = Math.toRadians(degrees) * turnRadius * TURN_CALIBRATION;
            int targetTicks = (int) Math.round(targetInches * COUNTS_PER_INCH_STRAIGHT);

            motor_front_left.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            motor_back_left.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            motor_front_right.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            motor_back_right.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            syncOdometryEncoders();

            motor_front_left.setTargetPosition(targetTicks);
            motor_back_left.setTargetPosition(targetTicks);
            motor_front_right.setTargetPosition(-targetTicks);
            motor_back_right.setTargetPosition(-targetTicks);

            motor_front_left.setMode(DcMotor.RunMode.RUN_TO_POSITION);
            motor_back_left.setMode(DcMotor.RunMode.RUN_TO_POSITION);
            motor_front_right.setMode(DcMotor.RunMode.RUN_TO_POSITION);
            motor_back_right.setMode(DcMotor.RunMode.RUN_TO_POSITION);

            motor_front_left.setPower(Math.abs(power));
            motor_back_left.setPower(Math.abs(power));
            motor_front_right.setPower(Math.abs(power));
            motor_back_right.setPower(Math.abs(power));

            while (opMode.opModeIsActive() &&
                    (motor_front_left.isBusy() || motor_back_left.isBusy() || motor_front_right.isBusy() || motor_back_right.isBusy())) {

                updateOdometry();
                opMode.telemetry.addData("Target Ticks", targetTicks);
                opMode.telemetry.addData("LF Pos", motor_front_left.getCurrentPosition());
                opMode.telemetry.addData("RF Pos", motor_front_right.getCurrentPosition());
                telemetryOdometry();
                opMode.telemetry.update();
            }

            stop();
            updateOdometry();

            motor_front_left.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            motor_back_left.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            motor_front_right.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            motor_back_right.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            syncOdometryEncoders();
        }
    }

    /**
     * IMU-based turn with smooth taper and brake stop to prevent end-of-turn shimmy.
     */
    public void turnDegreesIMU(double maxPower, double degrees, double timeoutS) {
        updateOdometry();
        setEncoderMode("RUN_USING_ENCODER");
        syncOdometryEncoders();

        double start = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES);
        double target = AngleUnit.normalizeDegrees(start - degrees);

        double kp = 0.009;
        double kd = 0.005;
        double prevError = AngleUnit.normalizeDegrees(target - start);
        int onTargetCount = 0;

        ElapsedTime t = new ElapsedTime();
        ElapsedTime loopTimer = new ElapsedTime();

        while (opMode.opModeIsActive() && t.seconds() < timeoutS) {
            double dt = Math.max(loopTimer.seconds(), 0.005);
            loopTimer.reset();

            double yaw = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES);
            double error = AngleUnit.normalizeDegrees(target - yaw);
            double dError = (error - prevError) / dt;
            prevError = error;

            if (Math.abs(error) < 2.5) {
                stop();
                updateOdometry();
                onTargetCount++;
                if (onTargetCount >= 3) break;
                opMode.idle();
                continue;
            } else {
                onTargetCount = 0;
            }

            double p = Range.clip((error * kp) + (dError * kd), -maxPower, maxPower);

            if (Math.abs(error) >= 10.0 && Math.abs(p) < 0.12) {
                p = Math.copySign(0.12, p);
            }

            turn(p);
            updateOdometry();

            opMode.telemetry.addData("IMU Turn Target", "%.1f", target);
            opMode.telemetry.addData("IMU Yaw", "%.1f", yaw);
            opMode.telemetry.addData("Error", "%.1f", error);
            telemetryOdometry();
            opMode.telemetry.update();
            opMode.idle();
        }
        stop();
        updateOdometry();
    }

    public void strafeInches(double power, double inches) {
        if (opMode.opModeIsActive()) {
            updateOdometry();
            int targetTicks = (int) (inches * COUNTS_PER_INCH_STRAFE);

            motor_front_left.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            motor_front_right.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            motor_back_left.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            motor_back_right.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            syncOdometryEncoders();

            motor_front_left.setTargetPosition(targetTicks);
            motor_front_right.setTargetPosition(-targetTicks);
            motor_back_left.setTargetPosition(-targetTicks);
            motor_back_right.setTargetPosition(targetTicks);

            motor_front_left.setMode(DcMotor.RunMode.RUN_TO_POSITION);
            motor_front_right.setMode(DcMotor.RunMode.RUN_TO_POSITION);
            motor_back_left.setMode(DcMotor.RunMode.RUN_TO_POSITION);
            motor_back_right.setMode(DcMotor.RunMode.RUN_TO_POSITION);

            motor_front_left.setPower(Math.abs(power));
            motor_front_right.setPower(Math.abs(power));
            motor_back_left.setPower(Math.abs(power));
            motor_back_right.setPower(Math.abs(power));

            while (opMode.opModeIsActive() &&
                    (motor_front_left.isBusy() || motor_front_right.isBusy() ||
                            motor_back_left.isBusy() || motor_back_right.isBusy())) {

                updateOdometry();
                opMode.telemetry.addData("Strafing Inches", inches);
                opMode.telemetry.addData("FL Ticks", motor_front_left.getCurrentPosition());
                opMode.telemetry.addData("FR Ticks", motor_front_right.getCurrentPosition());
                telemetryOdometry();
                opMode.telemetry.update();
            }

            stop();
            updateOdometry();

            motor_front_left.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            motor_front_right.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            motor_back_left.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            motor_back_right.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            syncOdometryEncoders();
        }
    }

    public void diagonalForSeconds(double power, double angle, double seconds) {
        runtime.reset();

        double radians = Math.toRadians(angle);
        double forward = Math.cos(radians);
        double strafe = Math.sin(radians);

        double frontLeftPower  = (forward + strafe) * power;
        double frontRightPower = (forward - strafe) * power;
        double backLeftPower   = (forward - strafe) * power;
        double backRightPower  = (forward + strafe) * power;

        double max = Math.max(Math.max(Math.abs(frontLeftPower), Math.abs(frontRightPower)),
                Math.max(Math.abs(backLeftPower), Math.abs(backRightPower)));
        if (max > 1.0) {
            frontLeftPower /= max;
            frontRightPower /= max;
            backLeftPower /= max;
            backRightPower /= max;
        }

        while (opMode.opModeIsActive() && runtime.seconds() < seconds) {
            motor_front_left.setPower(frontLeftPower);
            motor_front_right.setPower(frontRightPower);
            motor_back_left.setPower(backLeftPower);
            motor_back_right.setPower(backRightPower);

            updateOdometry();
            opMode.telemetry.addData("Driving Diagonally, Angle:", angle);
            opMode.telemetry.addData("Time left:", "%.2f", seconds - runtime.seconds());
            telemetryOdometry();
            opMode.telemetry.update();
        }
        stop();
        updateOdometry();
    }

    /**
     * Drives diagonally using encoders for a precise number of inches at a specific angle.
     */
    public void driveDiagonalInches(double power, double angle, double inches) {
        if (!opMode.opModeIsActive()) return;

        updateOdometry();
        power = Math.abs(power);
        inches = Math.abs(inches);
        angle = ((angle % 360) + 360) % 360;

        if (power > 1.0) power = 1.0;

        if (power == 0 || inches == 0) {
            stop();
            return;
        }

        double radians = Math.toRadians(angle);
        double forward = Math.cos(radians);
        double strafe = Math.sin(radians);

        double fl = forward + strafe;
        double fr = forward - strafe;
        double bl = forward - strafe;
        double br = forward + strafe;

        double max = Math.max(
                Math.max(Math.abs(fl), Math.abs(fr)),
                Math.max(Math.abs(bl), Math.abs(br))
        );

        if (max > 0) {
            fl /= max;
            fr /= max;
            bl /= max;
            br /= max;
        }

        double forwardSigned = inches * forward * COUNTS_PER_INCH_STRAIGHT;
        double strafeSigned = inches * strafe * COUNTS_PER_INCH_STRAFE;

        int flTarget = (int) Math.round(forwardSigned + strafeSigned);
        int frTarget = (int) Math.round(forwardSigned - strafeSigned);
        int blTarget = (int) Math.round(forwardSigned - strafeSigned);
        int brTarget = (int) Math.round(forwardSigned + strafeSigned);

        setEncoderMode("STOP_AND_RESET_ENCODER");
        syncOdometryEncoders();

        motor_front_left.setTargetPosition(flTarget);
        motor_front_right.setTargetPosition(frTarget);
        motor_back_left.setTargetPosition(blTarget);
        motor_back_right.setTargetPosition(brTarget);

        setEncoderMode("RUN_TO_POSITION");

        double minPower = 0.15;
        motor_front_left.setPower(Math.max(Math.abs(fl) * power, minPower));
        motor_front_right.setPower(Math.max(Math.abs(fr) * power, minPower));
        motor_back_left.setPower(Math.max(Math.abs(bl) * power, minPower));
        motor_back_right.setPower(Math.max(Math.abs(br) * power, minPower));

        long timeout = System.currentTimeMillis() + 10000;

        while (opMode.opModeIsActive()
                && (motor_front_left.isBusy()
                || motor_front_right.isBusy()
                || motor_back_left.isBusy()
                || motor_back_right.isBusy())
                && System.currentTimeMillis() < timeout) {

            updateOdometry();
            opMode.telemetry.addData("Angle", angle);
            opMode.telemetry.addData("Distance", inches);
            opMode.telemetry.addData("FL Target", flTarget);
            opMode.telemetry.addData("FL Current", motor_front_left.getCurrentPosition());
            telemetryOdometry();
            opMode.telemetry.update();

            opMode.idle();
        }

        stop();
        updateOdometry();
        setEncoderMode("RUN_USING_ENCODER");
        syncOdometryEncoders();
    }

    public void turnLeft() {
        turnDegreesIMU(0.4, -90, 3.0);
    }

    public void turnRight() {
        turnDegreesIMU(0.4, 90, 3.0);
    }
}