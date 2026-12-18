package racing.model;

/**
 * Base class of everything placed on the track (POLYMORPHISM).
 * The game loop just calls applyEffect(vehicle) - it never asks "what type are you?".
 */
public abstract class TrackObject {
    private final double centerX, centerY, width, height;
    private boolean active = true;

    protected TrackObject(double centerX, double centerY, double width, double height) {
        this.centerX = centerX;
        this.centerY = centerY;
        this.width = width;
        this.height = height;
    }

    /**
     * What happens to the vehicle that touches this object.
     * Returns true if something NEW happened (used to play a sound only once).
     * @param v
     * @return 
     */
    public abstract boolean applyEffect(Vehicle v);

    /** The sound/event that goes with this object.
     * @return  */
    public abstract RaceEvent getEvent();

    /** Only used by the drawing code to choose a look.
     * @return  */
    public abstract String getKind();

    protected void deactivate() { active = false; }

    public boolean isActive() { return active; }
    public Rect getBounds() { return new Rect(centerX - width / 2, centerY - height / 2, width, height); }
    public double getCenterX() { return centerX; }
    public double getCenterY() { return centerY; }
    public double getWidth() { return width; }
    public double getHeight() { return height; }
}
