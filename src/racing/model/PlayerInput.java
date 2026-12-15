/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package racing.model;

/**
 *
 * @author Sama Ayman
 */
/** Which controls a player is holding RIGHT NOW. The UI fills it, the logic reads it. */
public class PlayerInput {
    private boolean accelerate, brake, left, right;

    public void set(boolean accelerate, boolean brake, boolean left, boolean right) {
        this.accelerate = accelerate;
        this.brake = brake;
        this.left = left;
        this.right = right;
    }

    public boolean isAccelerate() { return accelerate; }
    public boolean isBrake() { return brake; }
    public boolean isLeft() { return left; }
    public boolean isRight() { return right; }
}