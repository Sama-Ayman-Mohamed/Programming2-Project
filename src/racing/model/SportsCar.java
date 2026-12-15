/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package racing.model;

/**
 *
 * @author Sama Ayman
 */
/** Fast and quick, but loses steering control for a while after hitting an obstacle. */
public class SportsCar extends Vehicle {
    public SportsCar() {
        super("Sports Car", 380, 260, 135, 44, 22);
    }

    @Override
    public void onObstacleHit() {
        reduceSpeedByPercent(0.30);
        loseSteering(1.5, 0.25);   // only 25% of normal steering for 1.5 s
    }

    @Override
    public String getSpecialEffect() {
        return "Loses more control after hitting an obstacle";
    }
}