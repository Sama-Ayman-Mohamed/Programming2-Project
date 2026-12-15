package racing.model;

/** BONUS: oil spill. The vehicle loses steering for 1 second and keeps sliding. */
public class OilSpill extends TrackObject {
    public OilSpill(double cx, double cy) { super(cx, cy, 64, 46); }

    @Override
    public boolean applyEffect(Vehicle v) {
        boolean wasSliding = v.isSliding();
        v.slipOnOil();
        return !wasSliding && v.isSliding();
    }

    @Override
    public RaceEvent getEvent() { return RaceEvent.OIL; }

    @Override
    public String getKind() { return "OIL"; }
}
