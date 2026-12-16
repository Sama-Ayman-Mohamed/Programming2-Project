package racing.model;

/** Everything chosen in the menu, bundled in one object (Java record = immutable data holder). */
public record RaceConfig(String name1, VehicleType type1,
                         String name2, VehicleType type2,
                         int laps) { }
