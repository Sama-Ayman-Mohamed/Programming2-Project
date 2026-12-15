package racing.model;

/** A cone. Disappears after being hit (rule used for ALL obstacles). */
public class Obstacle extends TrackObject {
    public Obstacle(double cx, double cy) { super(cx, cy, 30, 30); }

    @Override
    public boolean applyEffect(Vehicle v) {
        v.onObstacleHit();   // each vehicle decides how much it suffers
        deactivate();
        return true;
    }

    @Override
    public RaceEvent getEvent() { return RaceEvent.OBSTACLE; }

    @Override
    public String getKind() { return "OBSTACLE"; }
}
