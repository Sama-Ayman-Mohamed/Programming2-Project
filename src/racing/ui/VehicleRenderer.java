package racing.ui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;

/**
 * Draws each vehicle type with its own look (top-down view, facing east).
 * The caller does translate() + rotate() first, so everything is drawn around (0, 0).
 * Used by both the race scene and the menu preview.
 */
public final class VehicleRenderer {
    private VehicleRenderer() { }

    public static void drawShadow(GraphicsContext gc, double len, double wid) {
        gc.setFill(Color.rgb(0, 0, 0, 0.32));
        gc.fillRoundRect(-len / 2, -wid / 2, len, wid, 12, 12);
    }

    public static void draw(GraphicsContext gc, String type, double len, double wid,
                            Color color, boolean braking) {
        switch (type) {
            case "Truck" -> drawTruck(gc, len, wid, color, braking);
            case "Bike" -> drawBike(gc, len, wid, color, braking);
            default -> drawSportsCar(gc, len, wid, color, braking);
        }
    }

    private static LinearGradient bodyPaint(Color c, double wid) {
        return new LinearGradient(0, -wid / 2, 0, wid / 2, false, CycleMethod.NO_CYCLE,
                new Stop(0, c.brighter()), new Stop(0.5, c), new Stop(1, c.darker()));
    }

    private static void wheel(GraphicsContext gc, double cx, double cy, double w, double h) {
        gc.setFill(Color.rgb(18, 18, 18));
        gc.fillRoundRect(cx - w / 2, cy - h / 2, w, h, 3, 3);
    }

    private static Color brakeColor(boolean braking) {
        return braking ? Color.rgb(255, 40, 40) : Color.rgb(120, 10, 10);
    }

    // ---------------------------------------------------------------- sports car
    private static void drawSportsCar(GraphicsContext gc, double len, double wid, Color color, boolean braking) {
        double wx = len * 0.28;
        for (double sx : new double[]{wx, -wx}) {
            wheel(gc, sx, -wid / 2, len * 0.2, 5);
            wheel(gc, sx, wid / 2, len * 0.2, 5);
        }
        // body with a tapered nose
        gc.setFill(bodyPaint(color, wid));
        gc.beginPath();
        gc.moveTo(-len / 2, -wid / 2 + 2);
        gc.lineTo(len * 0.18, -wid / 2);
        gc.quadraticCurveTo(len / 2, -wid / 2 + 1, len / 2, -wid * 0.18);
        gc.lineTo(len / 2, wid * 0.18);
        gc.quadraticCurveTo(len / 2, wid / 2 - 1, len * 0.18, wid / 2);
        gc.lineTo(-len / 2, wid / 2 - 2);
        gc.closePath();
        gc.fill();
        gc.setStroke(Color.rgb(255, 255, 255, 0.6));
        gc.setLineWidth(1);
        gc.stroke();
        // racing stripe
        gc.setFill(Color.rgb(255, 255, 255, 0.85));
        gc.fillRect(-len / 2 + 3, -1.6, len - 6, 3.2);
        // windows
        gc.setFill(Color.rgb(18, 22, 38, 0.92));
        gc.fillRoundRect(-len * 0.05, -wid * 0.32, len * 0.26, wid * 0.64, 5, 5);
        gc.fillRoundRect(-len * 0.3, -wid * 0.28, len * 0.14, wid * 0.56, 4, 4);
        // spoiler
        gc.setFill(color.darker().darker());
        gc.fillRect(-len / 2 - 2, -wid / 2 - 1, 5, wid + 2);
        // lights
        gc.setFill(Color.rgb(255, 245, 160));
        gc.fillOval(len / 2 - 6, -wid * 0.34, 5, 4);
        gc.fillOval(len / 2 - 6, wid * 0.34 - 4, 5, 4);
        gc.setFill(brakeColor(braking));
        gc.fillRect(-len / 2 - 2, -wid / 2 + 2, 3, 4);
        gc.fillRect(-len / 2 - 2, wid / 2 - 6, 3, 4);
    }

    // --------------------------------------------------------------------- truck
    private static void drawTruck(GraphicsContext gc, double len, double wid, Color color, boolean braking) {
        for (double sx : new double[]{-len * 0.34, -len * 0.1, len * 0.3}) {
            wheel(gc, sx, -wid / 2, len * 0.16, 6);
            wheel(gc, sx, wid / 2, len * 0.16, 6);
        }
        // cargo box
        double boxLen = len * 0.62;
        gc.setFill(new LinearGradient(0, -wid / 2, 0, wid / 2, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(205, 210, 218)), new Stop(1, Color.rgb(120, 126, 136))));
        gc.fillRoundRect(-len / 2, -wid / 2 + 1, boxLen, wid - 2, 4, 4);
        gc.setStroke(Color.rgb(0, 0, 0, 0.25));
        gc.setLineWidth(1);
        for (double x = -len / 2 + 8; x < -len / 2 + boxLen - 2; x += 8) {
            gc.strokeLine(x, -wid / 2 + 3, x, wid / 2 - 3);
        }
        // cab
        gc.setFill(bodyPaint(color, wid));
        gc.fillRoundRect(len * 0.14, -wid / 2 + 1, len * 0.36, wid - 2, 8, 8);
        gc.setFill(Color.rgb(18, 22, 38, 0.92));
        gc.fillRoundRect(len * 0.34, -wid * 0.34, len * 0.12, wid * 0.68, 4, 4);
        // lights
        gc.setFill(Color.rgb(255, 245, 160));
        gc.fillRect(len / 2 - 3, -wid / 2 + 3, 3, 5);
        gc.fillRect(len / 2 - 3, wid / 2 - 8, 3, 5);
        gc.setFill(brakeColor(braking));
        gc.fillRect(-len / 2 - 1, -wid / 2 + 3, 3, 5);
        gc.fillRect(-len / 2 - 1, wid / 2 - 8, 3, 5);
    }

    // ---------------------------------------------------------------------- bike
    private static void drawBike(GraphicsContext gc, double len, double wid, Color color, boolean braking) {
        gc.setFill(Color.rgb(18, 18, 18));
        gc.fillRoundRect(len / 2 - 10, -2.5, 11, 5, 3, 3);   // front wheel
        gc.fillRoundRect(-len / 2 - 1, -2.5, 11, 5, 3, 3);   // rear wheel
        gc.setFill(bodyPaint(color, wid));
        gc.fillRoundRect(-len * 0.28, -wid * 0.3, len * 0.58, wid * 0.6, 6, 6);   // tank
        gc.setFill(Color.rgb(35, 40, 58));
        gc.fillOval(-len * 0.2, -wid * 0.52, len * 0.32, wid * 1.04);            // rider
        gc.setStroke(Color.rgb(35, 40, 58));
        gc.setLineWidth(2.5);
        gc.strokeLine(-len * 0.02, -wid * 0.4, len * 0.28, -wid * 0.5);          // arms
        gc.strokeLine(-len * 0.02, wid * 0.4, len * 0.28, wid * 0.5);
        gc.setStroke(Color.rgb(205, 205, 205));
        gc.setLineWidth(2);
        gc.strokeLine(len * 0.28, -wid * 0.58, len * 0.28, wid * 0.58);          // handlebar
        gc.setFill(color.brighter());
        gc.fillOval(-len * 0.04, -wid * 0.3, wid * 0.6, wid * 0.6);              // helmet
        gc.setFill(Color.rgb(255, 245, 160));
        gc.fillOval(len / 2 - 3, -2, 4, 4);
        gc.setFill(brakeColor(braking));
        gc.fillRect(-len / 2 - 1, -1.5, 2.5, 3);
    }
}
