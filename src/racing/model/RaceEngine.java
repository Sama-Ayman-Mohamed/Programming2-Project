package racing.model;

import java.util.ArrayList;
import java.util.List;

/**
 * The game rules and the game loop LOGIC (no drawing, no sound, no JavaFX).
 * The UI calls update(dt) every frame, then reads the state to draw it
 * and reads pollEvents() to play sounds.
 */
public class RaceEngine {
    public enum State { COUNTDOWN, RUNNING, FINISHED }

    private static final double COUNTDOWN_SECONDS = 3.0;
    private static final double CAR_COLLISION_DISTANCE = 32;

    private final Track track = new Track();
    private final Vehicle[] vehicles = new Vehicle[2];
    private final String[] names = new String[2];
    private final PlayerInput[] inputs = {new PlayerInput(), new PlayerInput()};
    private final int totalLaps;

    private final double[] lapStart = new double[2];   // race time when the current lap began
    private final double[] bestLap = new double[2];    // 0 = no lap finished yet
    private final double[] playerTime = new double[2]; // each player's own race clock
    private final List<RaceEvent> events = new ArrayList<>();

    private State state = State.COUNTDOWN;
    private double countdown = COUNTDOWN_SECONDS;
    private int lastCountShown = (int) COUNTDOWN_SECONDS;
    private double goFlash;          // keeps "GO!" on screen for a moment
    private double carHitCooldown;   // avoids a sound every single frame
    private double wallHitCooldown;
    private double raceTime;
    private int winner = -1;

    public RaceEngine(RaceConfig config) {
        names[0] = config.name1();
        names[1] = config.name2();
        vehicles[0] = config.type1().create();
        vehicles[1] = config.type2().create();
        totalLaps = config.laps();
        for (int i = 0; i < 2; i++) {
            vehicles[i].placeAt(track.getStartX(i), track.getStartY(i), 0);
        }
        events.add(RaceEvent.COUNT);   // beep for "3"
    }

    public void update(double dt) {
        dt = Math.min(dt, 0.05);     // avoid huge jumps if the window freezes
        switch (state) {
            case COUNTDOWN -> {
                countdown -= dt;     // players cannot move: vehicles are not updated
                int shown = (int) Math.ceil(countdown);
                if (countdown <= 0) {
                    state = State.RUNNING;
                    goFlash = 1.0;
                    events.add(RaceEvent.GO);
                } else if (shown != lastCountShown) {
                    lastCountShown = shown;
                    events.add(RaceEvent.COUNT);
                }
            }
            case RUNNING -> updateRace(dt);
            case FINISHED -> { }
        }
        if (goFlash > 0) goFlash -= dt;
    }

    private void updateRace(double dt) {
        raceTime += dt;
        carHitCooldown = Math.max(0, carHitCooldown - dt);
        wallHitCooldown = Math.max(0, wallHitCooldown - dt);

        for (int i = 0; i < vehicles.length; i++) {
            Vehicle v = vehicles[i];
            playerTime[i] += dt;     // each player has his own timer
            v.savePosition();
            v.update(dt, inputs[i]);
        }
        handleCarCollision();

        for (int i = 0; i < vehicles.length; i++) {
            Vehicle v = vehicles[i];
            handleWall(v);
            v.keepInside(Track.WIDTH, Track.HEIGHT);
            handleTrackObjects(v);
            handleLapProgress(i);
            if (v.getLap() >= totalLaps) {
                winner = i;
                state = State.FINISHED;
                events.add(RaceEvent.WIN);
                return;
            }
        }
    }

    /** The grass is a wall: if the body touches it, the move is cancelled and the vehicle stops. */
    private void handleWall(Vehicle v) {
        if (track.isBodyOnRoad(v.getBodyPoints())) return;
        boolean hard = Math.abs(v.getSpeed()) > 40;
        v.undoMove();
        if (hard && wallHitCooldown <= 0) {
            events.add(RaceEvent.WALL);
            wallHitCooldown = 0.3;
        }
    }

    /** The two vehicles push each other away and lose a little speed. */
    private void handleCarCollision() {
        Vehicle a = vehicles[0], b = vehicles[1];
        double dx = b.getX() - a.getX();
        double dy = b.getY() - a.getY();
        double dist = Math.hypot(dx, dy);
        if (dist >= CAR_COLLISION_DISTANCE) return;
        if (dist < 0.001) { dx = 1; dy = 0; dist = 1; }

        double nx = dx / dist, ny = dy / dist;                 // direction from a to b
        double push = (CAR_COLLISION_DISTANCE - dist) / 2 + 0.5;
        a.applyBump(-nx * push, -ny * push, 0.10);
        b.applyBump(nx * push, ny * push, 0.10);

        if (carHitCooldown <= 0) {
            events.add(RaceEvent.CAR_HIT);
            carHitCooldown = 0.4;
        }
    }

    /** Polymorphism in action: no instanceof, no type checks. */
    private void handleTrackObjects(Vehicle v) {
        for (TrackObject obj : track.getObjects()) {
            if (obj.isActive() && v.getBounds().intersects(obj.getBounds())) {
                if (obj.applyEffect(v)) events.add(obj.getEvent());
            }
        }
    }

    /** A lap counts only after ALL checkpoints, in order, and then the finish line. */
    private void handleLapProgress(int i) {
        Vehicle v = vehicles[i];
        Rect box = v.getBounds();
        int next = v.getCheckpointIndex();
        if (next < track.getCheckpoints().size()) {
            if (box.intersects(track.getCheckpoints().get(next))) {
                v.passCheckpoint();
                events.add(RaceEvent.CHECKPOINT);
            }
        } else if (box.intersects(track.getFinishLine())) {
            v.completeLap();  // also resets the checkpoint index -> no lap farming at the line
            double lapTime = raceTime - lapStart[i];
            lapStart[i] = raceTime;
            if (bestLap[i] == 0 || lapTime < bestLap[i]) bestLap[i] = lapTime;
            if (v.getLap() < totalLaps) events.add(RaceEvent.LAP);
        }
    }

    /** Returns the events since the last call and clears them (the UI plays sounds from this). */
    public List<RaceEvent> pollEvents() {
        List<RaceEvent> copy = new ArrayList<>(events);
        events.clear();
        return copy;
    }

    // ---------- read-only access for the UI ----------
    public Track getTrack() { return track; }
    public Vehicle getVehicle(int i) { return vehicles[i]; }
    public String getPlayerName(int i) { return names[i]; }
    public PlayerInput getInput(int i) { return inputs[i]; }
    public int getTotalLaps() { return totalLaps; }
    public State getState() { return state; }
    public double getRaceTime() { return raceTime; }
    public double getBestLap(int i) { return bestLap[i]; }
    public double getPlayerTime(int i) { return playerTime[i]; }
    public int getCountdownNumber() { return (int) Math.ceil(countdown); }
    public double getCountdownRemaining() { return Math.max(0, countdown); }
    public double getGoTimeLeft() { return Math.max(0, goFlash); }

    /** How far a player is in the race (laps + checkpoints + distance to the next target). */
    public double getProgress(int i) {
        Vehicle v = vehicles[i];
        int cps = track.getCheckpoints().size();
        Rect target = v.getCheckpointIndex() < cps
                ? track.getCheckpoints().get(v.getCheckpointIndex())
                : track.getFinishLine();
        double tx = target.getX() + target.getWidth() / 2;
        double ty = target.getY() + target.getHeight() / 2;
        double dist = Math.hypot(tx - v.getX(), ty - v.getY());
        return v.getLap() * (cps + 1) + v.getCheckpointIndex() + (1 - Math.min(1.0, dist / 2000.0)) * 0.99;
    }

    /** 1 = leading, 2 = behind. */
    public int getRank(int i) {
        return getProgress(1 - i) > getProgress(i) ? 2 : 1;
    }
    public boolean isGoVisible() { return goFlash > 0; }
    public int getWinner() { return winner; }
    public String getWinnerName() { return winner < 0 ? "" : names[winner]; }
}
