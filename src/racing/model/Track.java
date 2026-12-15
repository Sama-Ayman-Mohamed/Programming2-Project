package racing.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The whole layout lives here (NOT inside the vehicles):
 * road shape, start/finish line, checkpoints, obstacles, boosts, oil, start positions.
 * To make a new map, only this class changes.
 *
 * The road is the area between two rounded rectangles (outer - inner).
 * Everything else is grass, and the grass acts like a WALL: vehicles cannot enter it.
 * Cars drive counter-clockwise, starting on the bottom straight.
 */
public class Track {
    public static final double WIDTH = 1200;
    public static final double HEIGHT = 800;

    private final Rect outer = new Rect(40, 40, 1120, 720);
    private final double outerRadius = 150;
    private final Rect inner = new Rect(250, 200, 700, 400);
    private final double innerRadius = 90;

    private final Rect finishLine = new Rect(596, 600, 8, 160);
    private final List<Rect> checkpoints = new ArrayList<>();
    private final List<TrackObject> objects = new ArrayList<>();

    // x, y of each player's start position (behind the line, heading east)
    private final double[][] startPositions = {{540, 640}, {500, 720}};

    public Track() {
        buildCheckpoints();
        buildObjects();
    }

    private void buildCheckpoints() {
        // 5 invisible strips, each one covers the full width of the road. Order = driving order.
        checkpoints.add(new Rect(950, 480, 210, 20));  // 1: right side, going up
        checkpoints.add(new Rect(950, 250, 210, 20));  // 2: right side, upper
        checkpoints.add(new Rect(590, 40, 20, 160));   // 3: top, going left
        checkpoints.add(new Rect(40, 250, 210, 20));   // 4: left side, going down
        checkpoints.add(new Rect(40, 480, 210, 20));   // 5: left side, lower
    }

    private void buildObjects() {
        // Obstacles (cones)
        objects.add(new Obstacle(400, 700));
        objects.add(new Obstacle(800, 640));
        objects.add(new Obstacle(1050, 540));
        objects.add(new Obstacle(1000, 320));
        objects.add(new Obstacle(700, 90));
        objects.add(new Obstacle(380, 100));
        objects.add(new Obstacle(190, 330));
        objects.add(new Obstacle(170, 560));
        // Boost pads
        objects.add(new Boost(730, 690));
        objects.add(new Boost(1060, 360));
        objects.add(new Boost(820, 120));
        objects.add(new Boost(170, 430));
        // Oil spills (bonus)
        objects.add(new OilSpill(880, 720));
        objects.add(new OilSpill(1090, 430));
        objects.add(new OilSpill(480, 150));
        objects.add(new OilSpill(80, 390));
    }

    /** Road = inside the outer shape but outside the inner shape. */
    public boolean isOnRoad(double px, double py) {
        return insideRounded(outer, outerRadius, px, py)
            && !insideRounded(inner, innerRadius, px, py);
    }

    /** True only if every given point (the vehicle's body) is on the road, i.e. not touching the grass wall. */
    public boolean isBodyOnRoad(double[][] points) {
        for (double[] p : points) {
            if (!isOnRoad(p[0], p[1])) return false;
        }
        return true;
    }

    private boolean insideRounded(Rect r, double radius, double px, double py) {
        if (px < r.getX() || px > r.getX() + r.getWidth()
         || py < r.getY() || py > r.getY() + r.getHeight()) return false;
        // closest point on the "core" rectangle; inside if within `radius` of it
        double cx = Math.max(r.getX() + radius, Math.min(px, r.getX() + r.getWidth() - radius));
        double cy = Math.max(r.getY() + radius, Math.min(py, r.getY() + r.getHeight() - radius));
        double dx = px - cx, dy = py - cy;
        return dx * dx + dy * dy <= radius * radius;
    }

    public Rect getOuter() { return outer; }
    public double getOuterRadius() { return outerRadius; }
    public Rect getInner() { return inner; }
    public double getInnerRadius() { return innerRadius; }
    public Rect getFinishLine() { return finishLine; }
    public List<Rect> getCheckpoints() { return Collections.unmodifiableList(checkpoints); }
    public List<TrackObject> getObjects() { return Collections.unmodifiableList(objects); }
    public double getStartX(int player) { return startPositions[player][0]; }
    public double getStartY(int player) { return startPositions[player][1]; }
}
