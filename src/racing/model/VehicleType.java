/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package racing.model;

/**
 *
 * @author Sama Ayman
 */
/** The list of available vehicles. To add a new vehicle: new class + one line here. */
public enum VehicleType {
    SPORTS_CAR("Sports Car"),
    TRUCK("Truck"),
    BIKE("Bike");

    private final String label;

    VehicleType(String label) { this.label = label; }

    /** Factory: builds a fresh vehicle of this type. */
    public Vehicle create() {
        return switch (this) {
            case SPORTS_CAR -> new SportsCar();
            case TRUCK -> new Truck();
            case BIKE -> new Bike();
        };
    }

    @Override
    public String toString() { return label; }   // what the ComboBox shows
}
