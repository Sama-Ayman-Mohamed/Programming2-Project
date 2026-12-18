/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package racing.model;

/**
 *
 * @author Sama Ayman
 */
/**
 * Abstract base class of every vehicle (ABSTRACTION).
 * Holds the shared physics: gradual acceleration, heading-based movement (cos/sin),
 * handling-based steering, boost, oil sliding, the grass acting as a wall.
 * Each subclass only decides HOW it reacts to an obstacle (POLYMORPHISM).
 * All fields are private (ENCAPSULATION). No JavaFX in here.
 */
public abstract class Vehicle {

    // ---------- tuning constants ----------
    public static final double OIL_DURATION = 1.0;       // seconds without steering
    private static final double BOOST_DURATION = 2.0;    // seconds
    private static final double BOOST_SPEED_FACTOR = 1.5;
    private static final double FRICTION = 120;          // slow-down when no key is pressed
    private static final double BRAKE_FACTOR = 1.6;      // brake = 1.6 x acceleration
    private static final double OVER_SPEED_DECAY = 500;  // how fast extra speed fades away
    private static final double REVERSE_FACTOR = 0.4;    // reverse is slower than forward
    public static final double HITBOX = 24;              // size of the collision box

    // ---------- fixed identity ----------
    private final String name;
    private final double maxSpeed;      // pixels / second
    private final double acceleration;  // pixels / second^2
    private final double handling;      // degrees / second at full grip
    private final double length, width; // only used for drawing

    // ---------- changing state ----------
    private double x, y;
    private double heading;             // degrees. 0 = east, 90 = south (screen coordinates)
    private double speed;
    private int lap;
    private int checkpointIndex;
    private double boostTimer, oilTimer, oilImmunity;
    private double weakSteeringTimer, weakSteeringFactor = 1.0;
    private double prevX, prevY, prevHeading;   // last valid state (used when we hit a wall)

    protected Vehicle(String name, double maxSpeed, double acceleration,
                      double handling, double length, double width) {
        this.name = name;
        this.maxSpeed = maxSpeed;
        this.acceleration = acceleration;
        this.handling = handling;
        this.length = length;
        this.width = width;
    }

    // ---------- each vehicle type must implement these ----------
    /** Called when the vehicle hits an obstacle. Every type reacts differently. */
    public abstract void onObstacleHit();

    /** Short text describing the special behavior (shown in the menu).
     * @return  */
    public abstract String getSpecialEffect();

    // ---------- helpers for subclasses ----------
    protected void reduceSpeedByPercent(double percent) {
        if (speed > 0) speed -= speed * percent;
    }

    protected void loseSteering(double seconds, double factor) {
        weakSteeringTimer = seconds;
        weakSteeringFactor = factor;
    }

    // ---------- called by track objects ----------
    public void activateBoost() { boostTimer = BOOST_DURATION; }

    public void slipOnOil() {
        if (oilTimer <= 0 && oilImmunity <= 0) {
            oilTimer = OIL_DURATION;
            oilImmunity = OIL_DURATION + 1.5; // so one spill doesn't re-trigger instantly
        }
    }

    // ---------- race progress (controlled setters) ----------
    public void passCheckpoint() { checkpointIndex++; }

    public void completeLap() {
        lap++;
        checkpointIndex = 0;
    }

    public void placeAt(double x, double y, double heading) {
        this.x = x;
        this.y = y;
        this.heading = heading;
        speed = 0;
        lap = 0;
        checkpointIndex = 0;
        boostTimer = 0;
        oilTimer = 0;
        oilImmunity = 0;
        weakSteeringTimer = 0;
        weakSteeringFactor = 1.0;
    }

    /** Remembers the current state, so the engine can undo the move if the vehicle hits a wall. */
    public void savePosition() {
        prevX = x;
        prevY = y;
        prevHeading = heading;
    }

    /** The vehicle hit a wall (the grass): go back to the last valid state and stop dead. */
    public void undoMove() {
        x = prevX;
        y = prevY;
        heading = prevHeading;
        speed = 0;
    }

    /** Corners and edge middles of the (rotated) body, used to test if it touches the grass wall. */
    public double[][] getBodyPoints() {
        double rad = Math.toRadians(heading);
        double c = Math.cos(rad), s = Math.sin(rad);
        double hl = length / 2, hw = width / 2;
        double[][] local = {{hl, hw}, {hl, -hw}, {-hl, hw}, {-hl, -hw},
                            {hl, 0}, {-hl, 0}, {0, hw}, {0, -hw}};
        double[][] points = new double[local.length][2];
        for (int i = 0; i < local.length; i++) {
            points[i][0] = x + local[i][0] * c - local[i][1] * s;
            points[i][1] = y + local[i][0] * s + local[i][1] * c;
        }
        return points;
    }

    /** Called by the engine when two vehicles collide: pushes the vehicle away and costs some speed. */
    public void applyBump(double dx, double dy, double speedLoss) {
        x += dx;
        y += dy;
        if (speed > 0) speed *= (1 - speedLoss);
    }

    // ---------- the main update, called every frame ----------
    public void update(double dt, PlayerInput input) {
        tickTimers(dt);
        if (oilTimer <= 0) {            // on oil: no control, keep sliding
            applyPedals(dt, input);
            applySteering(dt, input);
        }
        limitSpeed(dt);
        move(dt);
    }

    private void tickTimers(double dt) {
        boostTimer = Math.max(0, boostTimer - dt);
        oilTimer = Math.max(0, oilTimer - dt);
        oilImmunity = Math.max(0, oilImmunity - dt);
        weakSteeringTimer = Math.max(0, weakSteeringTimer - dt);
    }

    private void applyPedals(double dt, PlayerInput in) {
        if (in.isAccelerate()) {
            double accel = acceleration * (boostTimer > 0 ? 2 : 1);
            speed += accel * dt;                       // gradual, never instant
        } else if (in.isBrake()) {
            speed -= acceleration * BRAKE_FACTOR * dt; // brakes, then reverses
        } else {
            double f = FRICTION * dt;                  // coast to a stop
            if (speed > f) speed -= f;
            else if (speed < -f) speed += f;
            else speed = 0;
        }
    }

    private void applySteering(double dt, PlayerInput in) {
        double dir = 0;
        if (in.isLeft()) dir -= 1;
        if (in.isRight()) dir += 1;

        double grip = Math.min(1.0, Math.abs(speed) / 80.0); // can't turn while standing still
        double turn = dir * handling * grip;                  // handling = how fast we can turn
        if (weakSteeringTimer > 0) turn *= weakSteeringFactor;
        if (speed < 0) turn = -turn;                          // steering flips in reverse

        heading = (heading + turn * dt) % 360;
        if (heading < 0) heading += 360;
    }

    private void limitSpeed(double dt) {
        double top = maxSpeed;
        if (boostTimer > 0) top *= BOOST_SPEED_FACTOR;
        if (speed > top) speed = Math.max(top, speed - OVER_SPEED_DECAY * dt); // fade smoothly
        speed = Math.max(speed, -maxSpeed * REVERSE_FACTOR);
    }

    private void move(double dt) {
        double rad = Math.toRadians(heading);
        x += Math.cos(rad) * speed * dt;   // always move where the vehicle is facing
        y += Math.sin(rad) * speed * dt;
    }

    /** Walls of the screen. Returns true if the vehicle touched one. */
    public boolean keepInside(double areaWidth, double areaHeight) {
        double m = HITBOX / 2;
        boolean hit = false;
        if (x < m) { x = m; hit = true; }
        if (y < m) { y = m; hit = true; }
        if (x > areaWidth - m) { x = areaWidth - m; hit = true; }
        if (y > areaHeight - m) { y = areaHeight - m; hit = true; }
        if (hit) speed *= 0.4;
        return hit;
    }

    // ---------- getters ----------
    public Rect getBounds() { return new Rect(x - HITBOX / 2, y - HITBOX / 2, HITBOX, HITBOX); }
    public String getName() { return name; }
    public double getMaxSpeed() { return maxSpeed; }
    public double getAcceleration() { return acceleration; }
    public double getHandling() { return handling; }
    public double getLength() { return length; }
    public double getWidth() { return width; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getHeading() { return heading; }
    public double getSpeed() { return speed; }
    public int getLap() { return lap; }
    public int getCheckpointIndex() { return checkpointIndex; }
    public boolean isBoosted() { return boostTimer > 0; }
    public boolean isSliding() { return oilTimer > 0; }
    public double getOilTimeLeft() { return oilTimer; }
}
