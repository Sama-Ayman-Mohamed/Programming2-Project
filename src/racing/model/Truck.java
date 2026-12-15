/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package racing.model;

/**
 *
 * @author Sama Ayman
 */
/** Slow and heavy: obstacles barely slow it down. */
public class Truck extends Vehicle {
    public Truck() {
        super("Truck", 250, 130, 90, 54, 28);
    }

    @Override
    public void onObstacleHit() {
        reduceSpeedByPercent(0.10);
    }

    @Override
    public String getSpecialEffect() {
        return "Obstacles slow it down much less";
    }
}