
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



/*
private Servo servo_turret;
private static final double TURRET_STEP_SPEED = 0.015; // max position change per loop cycle
private static final double TURRET_DEADZONE = 0.05;
private static final double TURRET_MIN_POS = 0.10;   // tune to prevent mechanical binding
private static final double TURRET_MAX_POS = 0.90;   // tune to prevent mechanical binding
private double servoPosition = 0.50;                   // start centered

// Hardware mapping (in runOpMode)
servo_turret = hardwareMap.get(Servo.class, "servo_turret");
// Flip to REVERSE if pushing stick left turns the turret right
servo_turret.setDirection(Servo.Direction.FORWARD);
servo_turret.setPosition(servoPosition);

// Loop control (in while (opModeIsActive()))
double turretStickX = gamepad2.left_stick_x;
if (Math.abs(turretStickX) <= TURRET_DEADZONE) {
    turretStickX = 0.0;
}
servoPosition += turretStickX * TURRET_STEP_SPEED;
servoPosition = Range.clip(servoPosition, TURRET_MIN_POS, TURRET_MAX_POS);
servo_turret.setPosition(servoPosition); */


//insert this code in the teleop
