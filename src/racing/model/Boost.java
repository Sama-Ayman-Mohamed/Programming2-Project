package racing.model;

/** Speed pad: temporary speed increase. Stays on the track and can be reused. */
public class Boost extends TrackObject {
    public Boost(double cx, double cy) { super(cx, cy, 64, 40); }

    @Override
    public boolean applyEffect(Vehicle v) {
        boolean fresh = !v.isBoosted();   // only "new" if the vehicle wasn't already boosted
        v.activateBoost();
        return fresh;
    }

    @Override
    public RaceEvent getEvent() { return RaceEvent.BOOST; }

    @Override
    public String getKind() { return "BOOST"; }
}
