package racing.ui;

import javafx.animation.AnimationTimer;
import javafx.animation.Animation;
import javafx.animation.ScaleTransition;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.util.Duration;
import racing.model.RaceConfig;
import racing.model.Track;
import racing.model.Vehicle;
import racing.model.VehicleType;

import java.util.Random;
import java.util.function.Consumer;

/** Scene 1: animated main menu with live 3D-style vehicle previews, lap selection and Start Race. */
public class MenuScene {

    private static final double W = Track.WIDTH, H = Track.HEIGHT;
    private static final double ROAD_Y = 725;

    private final StackPane root = new StackPane();
    private final Canvas bgCanvas = new Canvas(W, H);
    private final GraphicsContext bg = bgCanvas.getGraphicsContext2D();
    private final PlayerCard card1;
    private final PlayerCard card2;
    private final ToggleGroup lapGroup = new ToggleGroup();
    private final ScaleTransition pulse;
    private AnimationTimer timer;

    // animated background data
    private static final int STREAKS = 70;
    private final double[] sx = new double[STREAKS], sy = new double[STREAKS];
    private final double[] slen = new double[STREAKS], sspeed = new double[STREAKS];
    private final Color[] scol = new Color[STREAKS];
    private final LinearGradient sky = new LinearGradient(0, 0, 0, H, false, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#0f0c29")), new Stop(0.55, Color.web("#302b63")), new Stop(1, Color.web("#1b1b3a")));
    private double time;

    public MenuScene(Consumer<RaceConfig> onStart) {
        root.setPrefSize(W, H);

        Random rnd = new Random();
        Color[] neon = {Color.web("#00d2ff"), Color.web("#ff2e93"), Color.web("#ffb300"), Color.web("#7b61ff")};
        for (int i = 0; i < STREAKS; i++) {
            sx[i] = rnd.nextDouble() * W;
            sy[i] = rnd.nextDouble() * (ROAD_Y - 20);
            slen[i] = 60 + rnd.nextDouble() * 200;
            sspeed[i] = 250 + rnd.nextDouble() * 700;
            scol[i] = neon[rnd.nextInt(neon.length)];
        }

        // ----- title
        Label title = new Label("TOP-DOWN RACING");
        title.setStyle("-fx-font-size: 58px; -fx-font-weight: 900; -fx-font-style: italic;"
                + "-fx-text-fill: linear-gradient(to bottom, #ffffff, #7ee8ff);");
        title.setEffect(new DropShadow(28, Color.web("#00c6ff")));
        Label tagline = new Label("2 PLAYERS  •  ONE TRACK  •  ONE WINNER");
        tagline.setStyle("-fx-text-fill: rgba(255,255,255,0.7); -fx-font-size: 14px; -fx-font-weight: bold;");

        // ----- player cards
        card1 = new PlayerCard("PLAYER 1", "#ff4757", "W  A  S  D", "Player 1", VehicleType.SPORTS_CAR);
        card2 = new PlayerCard("PLAYER 2", "#1e90ff", "ARROW KEYS", "Player 2", VehicleType.BIKE);
        HBox cards = new HBox(30, card1, card2);
        cards.setAlignment(Pos.CENTER);

        // ----- laps
        Label lapsLabel = new Label("LAPS");
        lapsLabel.setStyle("-fx-text-fill: white; -fx-font-size: 20px; -fx-font-weight: bold;");
        ToggleButton l1 = lapButton(1);
        ToggleButton l3 = lapButton(3);
        ToggleButton l5 = lapButton(5);
        lapGroup.selectedToggleProperty().addListener((o, oldT, newT) -> {
            if (newT == null && oldT != null) oldT.setSelected(true);   // always keep one selected
        });
        l3.setSelected(true);
        HBox lapsRow = new HBox(12, lapsLabel, l1, l3, l5);
        lapsRow.setAlignment(Pos.CENTER);

        // ----- start
        Button start = new Button("START RACE");
        start.setStyle("-fx-background-color: linear-gradient(to bottom, #3ee27a, #1fb85c);"
                + "-fx-text-fill: white; -fx-font-size: 28px; -fx-font-weight: bold; -fx-padding: 10 70 10 70;"
                + "-fx-background-radius: 40; -fx-cursor: hand;"
                + "-fx-effect: dropshadow(gaussian, rgba(46,204,113,0.85), 26, 0.3, 0, 0);");
        start.setOnAction(e -> onStart.accept(new RaceConfig(
                card1.getPlayerName(), card1.getSelectedType(),
                card2.getPlayerName(), card2.getSelectedType(),
                (int) lapGroup.getSelectedToggle().getUserData())));
        pulse = new ScaleTransition(Duration.millis(750), start);
        pulse.setFromX(1.0);
        pulse.setFromY(1.0);
        pulse.setToX(1.05);
        pulse.setToY(1.05);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(Animation.INDEFINITE);
        pulse.play();

        Label help = new Label("P: pause     M: mute     F1: show checkpoints");
        help.setStyle("-fx-text-fill: rgba(255,255,255,0.6); -fx-font-size: 14px;");

        VBox content = new VBox(12, title, tagline, cards, lapsRow, start, help);
        content.setAlignment(Pos.TOP_CENTER);
        content.setStyle("-fx-padding: 18 0 0 0;");

        root.getChildren().addAll(bgCanvas, content);
        startAnimation();
    }

    public Pane getRoot() { return root; }

    /** Must be called when leaving the menu, otherwise the animation keeps running in the background. */
    public void stop() {
        if (timer != null) timer.stop();
        pulse.stop();
    }

    private ToggleButton lapButton(int laps) {
        String normal = "-fx-background-color: rgba(255,255,255,0.12); -fx-text-fill: white; -fx-font-size: 16px;"
                + "-fx-font-weight: bold; -fx-background-radius: 20; -fx-padding: 6 20 6 20; -fx-cursor: hand;";
        String selected = "-fx-background-color: linear-gradient(to bottom, #00d2ff, #0a8dff); -fx-text-fill: white;"
                + "-fx-font-size: 16px; -fx-font-weight: bold; -fx-background-radius: 20; -fx-padding: 6 20 6 20;"
                + "-fx-cursor: hand; -fx-effect: dropshadow(gaussian, rgba(0,210,255,0.8), 14, 0.3, 0, 0);";
        ToggleButton b = new ToggleButton(laps + (laps == 1 ? " LAP" : " LAPS"));
        b.setUserData(laps);
        b.setToggleGroup(lapGroup);
        b.setStyle(normal);
        b.selectedProperty().addListener((o, was, sel) -> b.setStyle(sel ? selected : normal));
        return b;
    }

    // -------------------------------------------------------- background animation
    private void startAnimation() {
        timer = new AnimationTimer() {
            private long last = 0;

            @Override
            public void handle(long now) {
                if (last == 0) { last = now; return; }
                double dt = Math.min((now - last) / 1_000_000_000.0, 0.05);
                last = now;
                time += dt;
                drawBackground(dt);
                card1.drawPreview(time);
                card2.drawPreview(time);
            }
        };
        timer.start();
    }

    private void drawBackground(double dt) {
        bg.setFill(sky);
        bg.fillRect(0, 0, W, H);
        bg.setFill(new RadialGradient(0, 0, W / 2, H * 0.38, 520, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 60, 150, 0.28)), new Stop(1, Color.rgb(255, 60, 150, 0))));
        bg.fillRect(0, 0, W, H);

        // speed streaks flying past
        bg.setLineWidth(2);
        for (int i = 0; i < STREAKS; i++) {
            sx[i] += sspeed[i] * dt;
            if (sx[i] - slen[i] > W) {
                sx[i] = -20;
                sy[i] = Math.random() * (ROAD_Y - 20);
            }
            Color c = scol[i];
            bg.setStroke(new LinearGradient(sx[i] - slen[i], 0, sx[i], 0, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.color(c.getRed(), c.getGreen(), c.getBlue(), 0)),
                    new Stop(1, Color.color(c.getRed(), c.getGreen(), c.getBlue(), 0.45))));
            bg.strokeLine(sx[i] - slen[i], sy[i], sx[i], sy[i]);
        }

        // road at the bottom with two cars racing
        bg.setFill(Color.rgb(22, 22, 34));
        bg.fillRect(0, ROAD_Y, W, H - ROAD_Y);
        bg.setStroke(Color.web("#00d2ff"));
        bg.setLineWidth(3);
        bg.strokeLine(0, ROAD_Y, W, ROAD_Y);
        bg.setStroke(Color.rgb(255, 255, 255, 0.5));
        bg.setLineWidth(4);
        bg.setLineDashes(30, 30);
        bg.setLineDashOffset(-(time * 420) % 60);
        bg.strokeLine(0, 762, W, 762);
        bg.setLineDashes((double[]) null);

        drawRacer("Sports Car", 44, 22, Color.web("#ff4757"), ((time * 430) % (W + 300)) - 150, 743);
        drawRacer("Bike", 36, 14, Color.web("#1e90ff"), ((time * 360 + 600) % (W + 300)) - 150, 781);
    }

    private void drawRacer(String type, double len, double wid, Color color, double x, double y) {
        bg.setFill(new LinearGradient(x - 160, 0, x, 0, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 255, 255, 0)), new Stop(1, Color.rgb(255, 255, 255, 0.22))));
        bg.fillRect(x - 160, y - 3, 160, 6);                       // speed trail
        bg.save();
        bg.translate(x, y);
        VehicleRenderer.draw(bg, type, len, wid, color, false);
        bg.restore();
    }

    // ------------------------------------------------------------- player card
    /** One player's box: name, vehicle dropdown, rotating preview, live stats. */
    private static class PlayerCard extends VBox {
        private final Color color;
        private final TextField nameField = new TextField();
        private final ComboBox<VehicleType> vehicleBox = new ComboBox<>();
        private final Canvas preview = new Canvas(420, 110);
        private final ProgressBar speedBar = new ProgressBar();
        private final ProgressBar accelBar = new ProgressBar();
        private final ProgressBar handlingBar = new ProgressBar();
        private final Label speedValue = valueLabel();
        private final Label accelValue = valueLabel();
        private final Label handlingValue = valueLabel();
        private final Label specialLabel = new Label();

        private String previewType = "";
        private double previewLen, previewWid;

        PlayerCard(String title, String hex, String controls, String defaultName, VehicleType defaultType) {
            super(8);
            this.color = Color.web(hex);
            setPrefWidth(480);
            setStyle("-fx-background-color: rgba(10,12,34,0.72); -fx-background-radius: 20;"
                    + "-fx-border-color: " + hex + "; -fx-border-width: 2; -fx-border-radius: 20; -fx-padding: 14 18 14 18;"
                    + "-fx-effect: dropshadow(gaussian, " + hex + ", 18, 0.15, 0, 0);");

            Label heading = new Label(title);
            heading.setStyle("-fx-text-fill: " + hex + "; -fx-font-size: 26px; -fx-font-weight: 900;");
            Label keys = new Label(controls);
            keys.setStyle("-fx-text-fill: rgba(255,255,255,0.75); -fx-font-size: 13px; -fx-font-weight: bold;"
                    + "-fx-background-color: rgba(255,255,255,0.12); -fx-background-radius: 8; -fx-padding: 3 10 3 10;");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox header = new HBox(heading, spacer, keys);
            header.setAlignment(Pos.CENTER_LEFT);

            nameField.setText(defaultName);
            nameField.setStyle("-fx-background-color: rgba(255,255,255,0.14); -fx-text-fill: white;"
                    + "-fx-background-radius: 10; -fx-font-size: 15px; -fx-padding: 6 10 6 10;");
            vehicleBox.getItems().addAll(VehicleType.values());
            vehicleBox.setValue(defaultType);
            vehicleBox.setPrefWidth(220);
            vehicleBox.setStyle("-fx-font-size: 15px; -fx-background-radius: 10;");
            vehicleBox.setOnAction(e -> refreshStats());

            for (ProgressBar b : new ProgressBar[]{speedBar, accelBar, handlingBar}) {
                b.setPrefWidth(230);
                b.setStyle("-fx-accent: " + hex + ";");
            }
            specialLabel.setWrapText(true);
            specialLabel.setStyle("-fx-text-fill: #ffd32a; -fx-font-size: 14px;");

            getChildren().addAll(header, nameField, vehicleBox, preview,
                    statRow("Top speed", speedBar, speedValue),
                    statRow("Acceleration", accelBar, accelValue),
                    statRow("Handling", handlingBar, handlingValue),
                    specialLabel);
            refreshStats();
        }

        private static Label valueLabel() {
            Label l = new Label();
            l.setStyle("-fx-text-fill: white; -fx-font-size: 15px; -fx-font-weight: bold;");
            return l;
        }

        private HBox statRow(String text, ProgressBar bar, Label value) {
            Label name = new Label(text);
            name.setStyle("-fx-text-fill: white; -fx-font-size: 15px;");
            name.setPrefWidth(110);
            value.setPrefWidth(50);
            HBox row = new HBox(10, name, bar, value);
            row.setAlignment(Pos.CENTER_LEFT);
            return row;
        }

        /** Stats are read straight from a Vehicle object: one single source of truth. */
        private void refreshStats() {
            Vehicle v = vehicleBox.getValue().create();
            speedBar.setProgress(v.getMaxSpeed() / 400.0);
            accelBar.setProgress(v.getAcceleration() / 300.0);
            handlingBar.setProgress(v.getHandling() / 200.0);
            speedValue.setText(String.valueOf((int) v.getMaxSpeed()));
            accelValue.setText(String.valueOf((int) v.getAcceleration()));
            handlingValue.setText(String.valueOf((int) v.getHandling()));
            specialLabel.setText("Special: " + v.getSpecialEffect());
            previewType = v.getName();
            previewLen = v.getLength();
            previewWid = v.getWidth();
        }

        /** The selected vehicle spins on a glowing platform. */
        void drawPreview(double t) {
            GraphicsContext g = preview.getGraphicsContext2D();
            double cx = 210, cy = 55;
            g.clearRect(0, 0, 420, 110);
            g.setFill(new RadialGradient(0, 0, cx, cy, 95, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.color(color.getRed(), color.getGreen(), color.getBlue(), 0.40)),
                    new Stop(1, Color.color(color.getRed(), color.getGreen(), color.getBlue(), 0))));
            g.fillOval(cx - 95, cy - 50, 190, 100);
            g.setStroke(Color.rgb(255, 255, 255, 0.28));
            g.setLineWidth(2);
            g.strokeOval(cx - 78, cy - 42, 156, 84);

            g.save();
            g.translate(cx, cy);
            g.rotate(t * 50);
            g.scale(1.9, 1.9);
            VehicleRenderer.drawShadow(g, previewLen, previewWid);
            VehicleRenderer.draw(g, previewType, previewLen, previewWid, color, false);
            g.restore();
        }

        String getPlayerName() {
            String n = nameField.getText().trim();
            return n.isEmpty() ? "Player" : n;
        }

        VehicleType getSelectedType() { return vehicleBox.getValue(); }
    }
}
