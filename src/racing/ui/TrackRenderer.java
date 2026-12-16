package racing.ui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.geometry.VPos;
import racing.model.Rect;
import racing.model.Track;

import java.util.Random;

/** Draws the STATIC part of the map once (grass, asphalt, curbs, trees, markings, finish line). */
public final class TrackRenderer {
    private static final double W = Track.WIDTH, H = Track.HEIGHT;

    private TrackRenderer() { }

    public static void draw(GraphicsContext gc, Track track) {
        drawGrass(gc);
        drawRoad(gc, track);
        drawMarkings(gc, track);
        drawCurbs(gc, track);
        drawTrees(gc);
        drawStartArea(gc, track);
    }

    // ------------------------------------------------------------------ helpers
    private static void roundedPath(GraphicsContext gc, double x, double y, double w, double h, double r) {
        gc.beginPath();
        gc.moveTo(x + r, y);
        gc.lineTo(x + w - r, y);
        gc.arcTo(x + w, y, x + w, y + r, r);
        gc.lineTo(x + w, y + h - r);
        gc.arcTo(x + w, y + h, x + w - r, y + h, r);
        gc.lineTo(x + r, y + h);
        gc.arcTo(x, y + h, x, y + h - r, r);
        gc.lineTo(x, y + r);
        gc.arcTo(x, y, x + r, y, r);
        gc.closePath();
    }

    private static void grassFill(GraphicsContext gc) {
        gc.setFill(new LinearGradient(0, 0, 0, H, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#35903f")), new Stop(1, Color.web("#256a30"))));
        gc.fillRect(0, 0, W, H);
        gc.setFill(Color.rgb(255, 255, 255, 0.05));            // mowing stripes
        for (int x = 0; x < W; x += 60) {
            if ((x / 60) % 2 == 0) gc.fillRect(x, 0, 60, H);
        }
    }

    // ------------------------------------------------------------------- layers
    private static void drawGrass(GraphicsContext gc) {
        grassFill(gc);
    }

    private static void drawRoad(GraphicsContext gc, Track track) {
        Rect o = track.getOuter();
        Rect in = track.getInner();

        gc.setFill(new LinearGradient(0, 0, W, H, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#4a4f58")), new Stop(1, Color.web("#30333a"))));
        roundedPath(gc, o.getX(), o.getY(), o.getWidth(), o.getHeight(), track.getOuterRadius());
        gc.fill();

        // inner island: re-draw the grass, clipped to the inner shape
        gc.save();
        roundedPath(gc, in.getX(), in.getY(), in.getWidth(), in.getHeight(), track.getInnerRadius());
        gc.clip();
        grassFill(gc);
        gc.restore();

        // asphalt grain
        Random rnd = new Random(7);
        for (int i = 0; i < 9000; i++) {
            double x = rnd.nextDouble() * W, y = rnd.nextDouble() * H;
            if (!track.isOnRoad(x, y)) continue;
            gc.setFill(rnd.nextBoolean() ? Color.rgb(255, 255, 255, 0.06) : Color.rgb(0, 0, 0, 0.10));
            gc.fillRect(x, y, 1.6, 1.6);
        }
    }

    private static void drawMarkings(GraphicsContext gc, Track track) {
        // dashed center line (halfway between the two edges)
        gc.setStroke(Color.rgb(255, 255, 255, 0.4));
        gc.setLineWidth(3);
        gc.setLineDashes(22, 22);
        roundedPath(gc, 145, 120, 910, 560, 120);
        gc.stroke();
        gc.setLineDashes((double[]) null);

        // direction arrows (cars drive counter-clockwise)
        chevrons(gc, 300, 720, 0);
        chevrons(gc, 1005, 430, -90);
        chevrons(gc, 620, 150, 180);
        chevrons(gc, 110, 300, 90);
    }

    private static void chevrons(GraphicsContext gc, double x, double y, double angle) {
        gc.save();
        gc.translate(x, y);
        gc.rotate(angle);
        gc.setStroke(Color.rgb(255, 255, 255, 0.22));
        gc.setLineWidth(6);
        gc.setLineCap(StrokeLineCap.ROUND);
        for (int k = 0; k < 3; k++) {
            double o = k * 16;
            gc.strokePolyline(new double[]{o - 8, o + 6, o - 8}, new double[]{-14, 0, 14}, 3);
        }
        gc.restore();
    }

    /** Red/white rumble strips on both edges: they also look like the walls of the track. */
    private static void drawCurbs(GraphicsContext gc, Track track) {
        Rect o = track.getOuter();
        Rect in = track.getInner();
        double[][] shapes = {
            {o.getX(), o.getY(), o.getWidth(), o.getHeight(), track.getOuterRadius()},
            {in.getX(), in.getY(), in.getWidth(), in.getHeight(), track.getInnerRadius()}
        };
        for (double[] s : shapes) {
            roundedPath(gc, s[0], s[1], s[2], s[3], s[4]);
            gc.setStroke(Color.rgb(0, 0, 0, 0.22));       // soft shadow on the grass
            gc.setLineWidth(24);
            gc.stroke();
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(12);
            gc.stroke();
            gc.setStroke(Color.web("#d62828"));
            gc.setLineDashes(24, 24);
            gc.stroke();
            gc.setLineDashes((double[]) null);
        }
    }

    private static void tree(GraphicsContext gc, double x, double y, double r) {
        gc.setFill(Color.rgb(0, 0, 0, 0.25));
        gc.fillOval(x - r + 4, y - r + 6, r * 2, r * 2);
        gc.setFill(new RadialGradient(0, 0, x - r * 0.3, y - r * 0.3, r * 1.4, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#7ddc68")), new Stop(1, Color.web("#1d6a2a"))));
        gc.fillOval(x - r, y - r, r * 2, r * 2);
    }

    private static void drawTrees(GraphicsContext gc) {
        for (int y = 130; y <= 670; y += 100) {          // left and right margins
            tree(gc, 20, y, 12);
            tree(gc, 1180, y, 12);
        }
        for (int x = 130; x <= 1070; x += 100) {         // top and bottom margins
            tree(gc, x, 20, 12);
            tree(gc, x, 780, 12);
        }
        tree(gc, 55, 55, 18);
        tree(gc, 1145, 55, 18);
        tree(gc, 55, 745, 18);
        tree(gc, 1145, 745, 18);
        tree(gc, 370, 520, 16);                           // inside the island
        tree(gc, 830, 520, 16);
        tree(gc, 400, 548, 14);
        tree(gc, 800, 548, 14);
    }

    private static void drawStartArea(GraphicsContext gc, Track track) {
        // grid boxes where the cars start
        gc.setStroke(Color.rgb(255, 255, 255, 0.55));
        gc.setLineWidth(2);
        for (int i = 0; i < 2; i++) {
            gc.strokeRect(track.getStartX(i) - 30, track.getStartY(i) - 17, 60, 34);
        }

        // checkered finish line
        Rect f = track.getFinishLine();
        for (int r = 0; r < 20; r++) {
            for (int c = 0; c < 2; c++) {
                gc.setFill((r + c) % 2 == 0 ? Color.WHITE : Color.rgb(20, 20, 20));
                gc.fillRect(f.getX() - 4 + c * 8, f.getY() + r * 8, 8, 8);
            }
        }

        gc.save();
        gc.translate(626, 680);
        gc.rotate(-90);
        gc.setFill(Color.rgb(255, 255, 255, 0.35));
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 22));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        gc.fillText("START / FINISH", 0, 0);
        gc.restore();
    }
}
