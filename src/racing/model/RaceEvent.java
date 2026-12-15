package racing.model;

/** Things that happen during a race. The engine records them, the UI reacts (sounds). */
public enum RaceEvent {
    COUNT, GO, OBSTACLE, BOOST, OIL, CAR_HIT, WALL, CHECKPOINT, LAP, WIN
}
