
/*
// Declaration
private DcMotor motor_turret;
private static final double TURRET_MAX_SPEED = 0.45;
private static final double TURRET_DEADZONE = 0.05;

// Hardware mapping (in runOpMode)
motor_turret = hardwareMap.get(DcMotor.class, "motor_turret");
// Flip to REVERSE if pushing stick left turns the turret right
motor_turret.setDirection(DcMotor.Direction.FORWARD);
motor_turret.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

// Loop control (in while (opModeIsActive()))
double turretStickX = gamepad2.left_stick_x;
if (Math.abs(turretStickX) <= TURRET_DEADZONE) {
    turretStickX = 0.0;
}
double turretPower = turretStickX * TURRET_MAX_SPEED;
motor_turret.setPower(turretPower);
*/ 


//insert this code in the teleop
