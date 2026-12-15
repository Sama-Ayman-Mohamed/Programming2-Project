/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package racing.model;

/**
 *
 * @author Sama Ayman
 */
/** Agile, but an obstacle costs a lot of speed. */
public class Bike extends Vehicle {
    public Bike() {
        super("Bike", 320, 200, 180, 36, 14);
    }

    @Override
    public void onObstacleHit() {
        reduceSpeedByPercent(0.50);
    }

    @Override
    public String getSpecialEffect() {
        return "Hitting an obstacle costs more speed";
    }
}