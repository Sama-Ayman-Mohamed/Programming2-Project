package racing.ui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Tiny particle system for visual effects only: smoke, flames, sparks, debris, confetti. */
public class ParticleSystem {
    private static final int MAX = 700;

    private static class Particle {
        double x, y, vx, vy, life, maxLife, size, grow, drag, alpha, rot, vrot;
        double r, g, b;
        boolean square;
    }

    private final List<Particle> particles = new ArrayList<>();
    private final Random random = new Random();

    private Particle add(double x, double y, double vx, double vy, double life,
                         double size, double grow, Color c, double alpha) {
        if (particles.size() >= MAX) particles.remove(0);
        Particle p = new Particle();
        p.x = x; p.y = y; p.vx = vx; p.vy = vy;
        p.life = life; p.maxLife = life;
        p.size = size; p.grow = grow; p.alpha = alpha;
        p.r = c.getRed(); p.g = c.getGreen(); p.b = c.getBlue();
        particles.add(p);
        return p;
    }

    private double rand(double min, double max) { return min + random.nextDouble() * (max - min); }

    public void smoke(double x, double y) {
        add(x, y, rand(-15, 15), rand(-15, 15), rand(0.45, 0.8), 4, 14, Color.gray(0.8), 0.35);
    }

    public void flame(double x, double y, double headingDeg) {
        double a = Math.toRadians(headingDeg + 180 + rand(-14, 14));
        double sp = rand(80, 170);
        Color c = random.nextBoolean() ? Color.web("#ff8c1a") : Color.web("#ffe066");
        add(x, y, Math.cos(a) * sp, Math.sin(a) * sp, rand(0.2, 0.35), 8, -6, c, 0.9);
    }

    public void spark(double x, double y) {
        double a = rand(0, Math.PI * 2);
        double sp = rand(100, 340);
        Particle p = add(x, y, Math.cos(a) * sp, Math.sin(a) * sp, rand(0.2, 0.5), 3.5, -2.5,
                Color.web("#ffd24a"), 1.0);
        p.drag = 3;
    }

    public void debris(double x, double y) {
        for (int i = 0; i < 10; i++) {
            double a = rand(0, Math.PI * 2);
            double sp = rand(60, 220);
            Particle p = add(x, y, Math.cos(a) * sp, Math.sin(a) * sp, rand(0.4, 0.8), 6, -3,
                    random.nextBoolean() ? Color.web("#ff7a00") : Color.WHITE, 1.0);
            p.square = true;
            p.rot = rand(0, 360);
            p.vrot = rand(-500, 500);
            p.drag = 2.5;
        }
    }

    public void oilDrop(double x, double y) {
        add(x + rand(-10, 10), y + rand(-10, 10), rand(-40, 40), rand(-40, 40), rand(0.3, 0.5), 5, -3,
                Color.web("#7b4bd6"), 0.8);
    }

    public void confetti(double x, double y) {
        Particle p = add(x, y, rand(-70, 70), rand(120, 260), rand(2.5, 3.5), 9, 0,
                Color.hsb(rand(0, 360), 0.85, 1.0), 1.0);
        p.square = true;
        p.rot = rand(0, 360);
        p.vrot = rand(-400, 400);
    }

    public void update(double dt) {
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.life -= dt;
            if (p.life <= 0) { it.remove(); continue; }
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            double keep = Math.max(0, 1 - p.drag * dt);
            p.vx *= keep;
            p.vy *= keep;
            p.rot += p.vrot * dt;
        }
    }

    public void draw(GraphicsContext gc) {
        for (Particle p : particles) {
            double t = p.life / p.maxLife;                       // 1 -> 0
            double a = Math.max(0, Math.min(1, p.alpha * t));
            double s = Math.max(0.5, p.size + p.grow * (1 - t));
            gc.setFill(Color.color(p.r, p.g, p.b, a));
            if (p.square) {
                gc.save();
                gc.translate(p.x, p.y);
                gc.rotate(p.rot);
                gc.fillRect(-s / 2, -s / 3, s, s * 0.66);
                gc.restore();
            } else {
                gc.fillOval(p.x - s / 2, p.y - s / 2, s, s);
            }
        }
    }
}
