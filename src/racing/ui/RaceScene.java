package racing.ui;

import javafx.animation.AnimationTimer;
import javafx.animation.ScaleTransition;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;
import racing.model.PlayerInput;
import racing.model.RaceEngine;
import racing.model.RaceEvent;
import racing.model.Rect;
import racing.model.Track;
import racing.model.TrackObject;
import racing.model.Vehicle;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Scene 2: the race. This class ONLY draws (track, cars, effects, HUD) and reads the keyboard.
 * All rules live in RaceEngine. Every frame:  keys -> engine.update(dt) -> effects -> draw.
 *
 * Layers (bottom to top): static map | tire marks | cars + effects | vignette | HUD.
 */
public class RaceScene {

    private static final double W = Track.WIDTH, H = Track.HEIGHT;
    private static final String[] PLAYER_HEX = {"#ff4757", "#1e90ff"};

    private final RaceEngine engine;
    private final Runnable onRestart;
    private final Runnable onMenu;

    // ----- layers
    private final Pane root = new Pane();
    private final Pane world = new Pane();                       // shakes when something crashes
    private final Canvas bgCanvas = new Canvas(W, H);            // drawn once
    private final Canvas skidCanvas = new Canvas(W, H);          // tire marks (never cleared)
    private final Canvas fgCanvas = new Canvas(W, H);            // redrawn every frame
    private final GraphicsContext skid = skidCanvas.getGraphicsContext2D();
    private final GraphicsContext gc = fgCanvas.getGraphicsContext2D();

    private final ParticleSystem particles = new ParticleSystem();
    private final Random random = new Random();
    private final Set<KeyCode> pressed = new HashSet<>();        // handles many keys at once
    private final SoundManager sound = new SoundManager();

    // ----- HUD
    private final Canvas[] gauges = new Canvas[2];
    private final Label[] rankLabels = new Label[2];
    private final Label[] lapLabels = new Label[2];
    private final Label[] timeLabels = new Label[2];
    private final Label[] bestLapLabels = new Label[2];
    private final Label[] statusLabels = new Label[2];
    private final String[] lastStatus = {"", ""};
    private final int[] lastRank = {0, 0};
    private Label countdownLabel;
    private Label pauseLabel;
    private Label hintLabel;
    private String lastCountText = "";

    // ----- visual-only state
    private final double[][] lastWheels = new double[2][4];
    private final boolean[] hasLastWheels = new boolean[2];
    private final double[] prevSpeed = new double[2];
    private final boolean[] objectWasActive;
    private double shake;
    private double confettiTimer;

    private AnimationTimer timer;
    private boolean debug;          // F1 shows the invisible checkpoints
    private boolean winnerShown;
    private boolean paused;

    public RaceScene(RaceEngine engine, Runnable onRestart, Runnable onMenu) {
        this.engine = engine;
        this.onRestart = onRestart;
        this.onMenu = onMenu;

        objectWasActive = new boolean[engine.getTrack().getObjects().size()];
        java.util.Arrays.fill(objectWasActive, true);

        root.setPrefSize(W, H);
        root.setStyle("-fx-background-color: #14301a;");
        world.setPrefSize(W, H);

        TrackRenderer.draw(bgCanvas.getGraphicsContext2D(), engine.getTrack());   // static map, once
        world.getChildren().addAll(bgCanvas, skidCanvas, fgCanvas);
        root.getChildren().add(world);

        Rectangle vignette = new Rectangle(W, H);                // dark corners = cinematic look
        vignette.setMouseTransparent(true);
        vignette.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.75, true, CycleMethod.NO_CYCLE,
                new Stop(0.55, Color.rgb(0, 0, 0, 0)), new Stop(1, Color.rgb(0, 0, 0, 0.5))));
        root.getChildren().add(vignette);

        buildHud();
    }

    public Pane getRoot() { return root; }

    // ------------------------------------------------------------------ input
    public void attachKeys(Scene scene) {
        // Event FILTERS run before JavaFX's own arrow-key focus navigation,
        // so the arrow keys always reach the game.
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            KeyCode c = e.getCode();
            if (c == KeyCode.F1) {
                if (pressed.add(c)) debug = !debug;
            } else if (c == KeyCode.P || c == KeyCode.ESCAPE) {
                if (pressed.add(c)) togglePause();
            } else if (c == KeyCode.M) {
                if (pressed.add(c)) { sound.toggleMute(); updateHint(); }
            } else {
                pressed.add(c);
            }
            if (isGameKey(c)) e.consume();
        });
        scene.addEventFilter(KeyEvent.KEY_RELEASED, e -> {
            pressed.remove(e.getCode());
            if (isGameKey(e.getCode())) e.consume();
        });
        // if the window loses focus, forget held keys (avoids a "stuck" key)
        scene.windowProperty().addListener((o, oldW, newW) -> {
            if (newW != null) newW.focusedProperty().addListener((a, was, now) -> {
                if (!now) pressed.clear();
            });
        });
        root.setFocusTraversable(true);
        root.requestFocus();
    }

    private boolean isGameKey(KeyCode c) {
        return c == KeyCode.UP || c == KeyCode.DOWN || c == KeyCode.LEFT || c == KeyCode.RIGHT
            || c == KeyCode.W || c == KeyCode.A || c == KeyCode.S || c == KeyCode.D
            || c == KeyCode.P || c == KeyCode.M || c == KeyCode.ESCAPE;
    }

    private void readKeys() {
        engine.getInput(0).set(pressed.contains(KeyCode.W), pressed.contains(KeyCode.S),
                               pressed.contains(KeyCode.A), pressed.contains(KeyCode.D));
        // Player 2: arrow keys
        engine.getInput(1).set(pressed.contains(KeyCode.UP), pressed.contains(KeyCode.DOWN),
                               pressed.contains(KeyCode.LEFT), pressed.contains(KeyCode.RIGHT));
    }

    // -------------------------------------------------------------- game loop
    public void start() {
        timer = new AnimationTimer() {
            private long last = 0;

            @Override
            public void handle(long now) {
                if (last == 0) { last = now; return; }
                double dt = Math.min((now - last) / 1_000_000_000.0, 0.05);
                last = now;

                if (!paused) {
                    readKeys();
                    engine.update(dt);
                    handleEvents();
                    emitEffects(dt);
                    particles.update(dt);
                    updateSkidMarks();
                    shake = Math.max(0, shake - dt * 3);
                }
                world.setTranslateX(shake > 0 ? (random.nextDouble() - 0.5) * 16 * shake : 0);
                world.setTranslateY(shake > 0 ? (random.nextDouble() - 0.5) * 16 * shake : 0);

                draw();
                updateHud();
            }
        };
        timer.start();
    }

    public void stop() {
        if (timer != null) timer.stop();
        sound.shutdown();
    }

    private void togglePause() {
        if (engine.getState() == RaceEngine.State.FINISHED) return;
        paused = !paused;
        pauseLabel.setVisible(paused);
    }

    /** Sounds + screen shake for the things the engine reports. */
    private void handleEvents() {
        for (RaceEvent e : engine.pollEvents()) {
            sound.play(e);
            switch (e) {
                case OBSTACLE -> shake = Math.max(shake, 0.5);
                case WALL -> shake = Math.max(shake, 0.8);
                case CAR_HIT -> {
                    shake = Math.max(shake, 0.6);
                    Vehicle a = engine.getVehicle(0), b = engine.getVehicle(1);
                    for (int k = 0; k < 14; k++) {
                        particles.spark((a.getX() + b.getX()) / 2, (a.getY() + b.getY()) / 2);
                    }
                }
                case WIN -> confettiTimer = 3.0;
                default -> { }
            }
        }
    }

    /** Smoke, flames, oil drops, crash sparks, cone debris, confetti. */
    private void emitEffects(double dt) {
        boolean running = engine.getState() == RaceEngine.State.RUNNING;
        for (int i = 0; i < 2; i++) {
            Vehicle v = engine.getVehicle(i);
            PlayerInput in = engine.getInput(i);
            double rad = Math.toRadians(v.getHeading());
            double c = Math.cos(rad), s = Math.sin(rad);
            double rearX = v.getX() - c * v.getLength() / 2;
            double rearY = v.getY() - s * v.getLength() / 2;

            if (running && in.isAccelerate() && v.getSpeed() > 20 && !v.isSliding()) particles.smoke(rearX, rearY);
            if (running && v.isBoosted()) {
                for (int k = 0; k < 3; k++) particles.flame(rearX, rearY, v.getHeading());
            }
            if (v.isSliding()) particles.oilDrop(v.getX(), v.getY());

            if (prevSpeed[i] > 120 && v.getSpeed() < 1) {             // we just hit the wall
                for (int k = 0; k < 14; k++) {
                    particles.spark(v.getX() + c * v.getLength() / 2, v.getY() + s * v.getLength() / 2);
                }
            }
            prevSpeed[i] = v.getSpeed();
        }

        List<TrackObject> objects = engine.getTrack().getObjects();
        for (int k = 0; k < objects.size(); k++) {                    // cone just got hit -> debris
            boolean active = objects.get(k).isActive();
            if (objectWasActive[k] && !active) {
                particles.debris(objects.get(k).getCenterX(), objects.get(k).getCenterY());
            }
            objectWasActive[k] = active;
        }

        if (confettiTimer > 0) {
            confettiTimer -= dt;
            for (int k = 0; k < 4; k++) particles.confetti(random.nextDouble() * W, -10);
        }
    }

    /** Dark tire marks on the asphalt when drifting, braking hard or sliding on oil. */
    private void updateSkidMarks() {
        for (int i = 0; i < 2; i++) {
            Vehicle v = engine.getVehicle(i);
            PlayerInput in = engine.getInput(i);
            boolean marking = engine.getState() == RaceEngine.State.RUNNING
                    && (v.isSliding()
                        || (Math.abs(v.getSpeed()) > 180 && (in.isLeft() || in.isRight()))
                        || (in.isBrake() && v.getSpeed() > 150));

            double rad = Math.toRadians(v.getHeading());
            double c = Math.cos(rad), s = Math.sin(rad);
            double rx = v.getX() - c * v.getLength() * 0.3;
            double ry = v.getY() - s * v.getLength() * 0.3;
            double off = v.getWidth() * 0.38;
            double[] now = {rx - s * off, ry + c * off, rx + s * off, ry - c * off};

            if (marking && hasLastWheels[i]) {
                skid.setStroke(Color.rgb(8, 8, 8, 0.30));
                skid.setLineWidth(3);
                skid.setLineCap(StrokeLineCap.ROUND);
                skid.strokeLine(lastWheels[i][0], lastWheels[i][1], now[0], now[1]);
                skid.strokeLine(lastWheels[i][2], lastWheels[i][3], now[2], now[3]);
            }
            hasLastWheels[i] = marking;
            System.arraycopy(now, 0, lastWheels[i], 0, 4);
        }
    }

    // ------------------------------------------------------------------- HUD
    private void buildHud() {
        countdownLabel = new Label("");
        countdownLabel.setPrefSize(700, 140);
        countdownLabel.setAlignment(Pos.CENTER);
        countdownLabel.setMouseTransparent(true);
        countdownLabel.setEffect(new DropShadow(30, Color.web("#ff9f1a")));
        countdownLabel.relocate(250, 430);

        pauseLabel = new Label("PAUSED\nPress P to continue");
        pauseLabel.setStyle("-fx-text-fill: white; -fx-font-size: 44px; -fx-font-weight: bold;");
        pauseLabel.setTextAlignment(TextAlignment.CENTER);
        pauseLabel.setPrefSize(700, 140);
        pauseLabel.setAlignment(Pos.CENTER);
        pauseLabel.setEffect(new DropShadow(20, Color.web("#00d2ff")));
        pauseLabel.relocate(250, 430);
        pauseLabel.setVisible(false);

        hintLabel = new Label();
        hintLabel.setStyle("-fx-text-fill: rgba(255,255,255,0.7); -fx-font-size: 14px;");
        hintLabel.setPrefWidth(700);
        hintLabel.setAlignment(Pos.CENTER);
        hintLabel.relocate(250, 572);
        updateHint();

        VBox p1 = buildPanel(0);
        VBox p2 = buildPanel(1);
        p1.relocate(280, 245);
        p2.relocate(610, 245);
        root.getChildren().addAll(p1, p2, countdownLabel, pauseLabel, hintLabel);
    }

    private VBox buildPanel(int i) {
        Vehicle v = engine.getVehicle(i);
        String hex = PLAYER_HEX[i];

        Label name = new Label(engine.getPlayerName(i).toUpperCase());
        name.setStyle("-fx-text-fill: " + hex + "; -fx-font-size: 18px; -fx-font-weight: bold;");
        Label car = new Label(v.getName());
        car.setStyle("-fx-text-fill: rgba(255,255,255,0.65); -fx-font-size: 12px;");
        VBox titles = new VBox(0, name, car);

        rankLabels[i] = new Label("1ST");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(titles, spacer, rankLabels[i]);
        header.setAlignment(Pos.CENTER_LEFT);

        gauges[i] = new Canvas(110, 110);
        lapLabels[i] = new Label();
        lapLabels[i].setStyle("-fx-text-fill: white; -fx-font-size: 20px; -fx-font-weight: bold;");
        timeLabels[i] = new Label();
        timeLabels[i].setStyle("-fx-text-fill: white; -fx-font-size: 20px; "
                + "-fx-font-family: 'Consolas', 'Courier New', monospace;");
        bestLapLabels[i] = new Label();
        bestLapLabels[i].setStyle("-fx-text-fill: rgba(255,255,255,0.6); -fx-font-size: 13px;");
        statusLabels[i] = new Label();
        VBox info = new VBox(4, lapLabels[i], timeLabels[i], bestLapLabels[i], statusLabels[i]);
        HBox body = new HBox(14, gauges[i], info);
        body.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(6, header, body);
        box.setPrefSize(310, 175);
        box.setStyle("-fx-background-color: rgba(10,14,25,0.80); -fx-background-radius: 14;"
                + "-fx-border-color: " + hex + "; -fx-border-width: 0 0 0 4; -fx-border-radius: 14;"
                + "-fx-padding: 8 14 8 14;");
        return box;
    }

    private void updateHint() {
        hintLabel.setText("P: Pause     M: Sound " + (sound.isMuted() ? "OFF" : "ON") + "     F1: Checkpoints");
    }

    private void updateHud() {
        for (int i = 0; i < 2; i++) {
            Vehicle v = engine.getVehicle(i);
            int shownLap = Math.min(v.getLap() + 1, engine.getTotalLaps());
            lapLabels[i].setText("LAP " + shownLap + " / " + engine.getTotalLaps());
            timeLabels[i].setText(formatTime(engine.getPlayerTime(i)));
            double best = engine.getBestLap(i);
            bestLapLabels[i].setText("Best lap  " + (best > 0 ? formatTime(best) : "--:--.--"));

            int rank = engine.getRank(i);
            if (rank != lastRank[i]) {
                lastRank[i] = rank;
                rankLabels[i].setText(rank == 1 ? "1ST" : "2ND");
                rankLabels[i].setStyle("-fx-font-weight: bold; -fx-font-size: 16px; -fx-padding: 2 12 2 12;"
                        + "-fx-background-radius: 12;"
                        + (rank == 1 ? "-fx-background-color: #ffd32a; -fx-text-fill: #222;"
                                     : "-fx-background-color: rgba(255,255,255,0.2); -fx-text-fill: white;"));
            }

            String status = "";
            String color = "#ffd32a";
            if (v.isSliding()) { status = "OIL SLICK!"; color = "#b388ff"; }
            else if (v.isBoosted()) { status = "BOOST!"; color = "#00d2ff"; }
            if (!status.equals(lastStatus[i])) {
                lastStatus[i] = status;
                statusLabels[i].setText(status);
                statusLabels[i].setStyle("-fx-text-fill: " + color + "; -fx-font-size: 15px; -fx-font-weight: bold;");
            }
            drawGauge(i);
        }
        updateCountdown();

        if (engine.getState() == RaceEngine.State.FINISHED && !winnerShown) {
            winnerShown = true;
            showWinnerPopup();
        }
    }

    /** Circular speedometer: arc fills with speed, the number is the speed in km/h. */
    private void drawGauge(int i) {
        Vehicle v = engine.getVehicle(i);
        GraphicsContext g = gauges[i].getGraphicsContext2D();
        g.clearRect(0, 0, 110, 110);
        double frac = Math.min(1.0, Math.abs(v.getSpeed()) / (v.getMaxSpeed() * 1.5));

        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineWidth(10);
        g.setStroke(Color.rgb(255, 255, 255, 0.15));
        g.strokeArc(10, 10, 90, 90, 225, -270, ArcType.OPEN);
        g.setStroke(v.isBoosted() ? Color.web("#00d2ff") : Color.web(PLAYER_HEX[i]));
        if (frac > 0.005) g.strokeArc(10, 10, 90, 90, 225, -270 * frac, ArcType.OPEN);

        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.setFill(Color.WHITE);
        g.setFont(Font.font("Arial", FontWeight.BOLD, 26));
        g.fillText(String.valueOf((int) Math.round(Math.abs(v.getSpeed()) * 0.5)), 55, 50);
        g.setFill(Color.rgb(255, 255, 255, 0.6));
        g.setFont(Font.font("Arial", 11));
        g.fillText("km/h", 55, 72);
    }

    /** 3 - 2 - 1 numbers "pop" (big and fading), then GO! in green. */
    private void updateCountdown() {
        String text = "";
        double scale = 1, opacity = 1;
        switch (engine.getState()) {
            case COUNTDOWN -> {
                int n = engine.getCountdownNumber();
                text = String.valueOf(n);
                double t = 1 - (engine.getCountdownRemaining() - (n - 1));   // 0 -> 1 inside each second
                scale = 1.0 + 0.6 * (1 - t);
                opacity = 1 - 0.7 * t;
            }
            case RUNNING -> {
                if (engine.isGoVisible()) {
                    double left = engine.getGoTimeLeft();                     // 1 -> 0
                    text = "GO!";
                    scale = 1.0 + (1 - left) * 0.8;
                    opacity = left;
                }
            }
            default -> { }
        }
        if (!text.equals(lastCountText)) {
            lastCountText = text;
            countdownLabel.setText(text);
            String col = text.equals("GO!") ? "#2ecc71" : "#ffd32a";
            countdownLabel.setStyle("-fx-font-size: 110px; -fx-font-weight: 900; -fx-text-fill: " + col + ";");
        }
        countdownLabel.setScaleX(scale);
        countdownLabel.setScaleY(scale);
        countdownLabel.setOpacity(opacity);
    }

    private static String formatTime(double t) {
        int minutes = (int) (t / 60);
        return String.format("%02d:%05.2f", minutes, t - minutes * 60);
    }

    private Button styledButton(String text, String colorHex) {
        Button b = new Button(text);
        b.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white; -fx-cursor: hand;"
                + "-fx-background-radius: 25; -fx-padding: 10 28 10 28; -fx-background-color: " + colorHex + ";");
        b.setOnMouseEntered(e -> { b.setScaleX(1.08); b.setScaleY(1.08); });
        b.setOnMouseExited(e -> { b.setScaleX(1.0); b.setScaleY(1.0); });
        return b;
    }

    private void showWinnerPopup() {
        int w = engine.getWinner();
        String hex = PLAYER_HEX[w];

        Label crown = new Label("WINNER");
        crown.setStyle("-fx-text-fill: #ffd32a; -fx-font-size: 22px; -fx-font-weight: bold;");
        Label name = new Label(engine.getWinnerName().toUpperCase());
        name.setStyle("-fx-text-fill: " + hex + "; -fx-font-size: 48px; -fx-font-weight: 900;");
        name.setEffect(new DropShadow(20, Color.web(hex)));
        Label car = new Label(engine.getVehicle(w).getName());
        car.setStyle("-fx-text-fill: rgba(255,255,255,0.7); -fx-font-size: 16px;");

        Label time = new Label("TOTAL TIME   " + formatTime(engine.getPlayerTime(w)));
        time.setStyle("-fx-text-fill: white; -fx-font-size: 24px; -fx-font-weight: bold;");
        double best = engine.getBestLap(w);
        Label bestLap = new Label("Best lap   " + (best > 0 ? formatTime(best) : "--:--.--"));
        bestLap.setStyle("-fx-text-fill: rgba(255,255,255,0.7); -fx-font-size: 16px;");

        Button restart = styledButton("RESTART", "#2ecc71");
        restart.setOnAction(e -> onRestart.run());
        Button menu = styledButton("BACK TO MENU", "#e67e22");
        menu.setOnAction(e -> onMenu.run());
        HBox buttons = new HBox(20, restart, menu);
        buttons.setAlignment(Pos.CENTER);

        VBox popup = new VBox(8, crown, name, car, time, bestLap, buttons);
        popup.setAlignment(Pos.CENTER);
        popup.setPrefSize(520, 330);
        popup.setStyle("-fx-background-color: linear-gradient(to bottom, #1c2340, #0d1020);"
                + "-fx-background-radius: 26; -fx-border-color: #ffd32a; -fx-border-width: 3; -fx-border-radius: 26;");
        popup.setEffect(new DropShadow(40, Color.rgb(255, 211, 42, 0.6)));
        popup.relocate((W - 520) / 2, (H - 330) / 2);

        Rectangle dim = new Rectangle(W, H, Color.rgb(0, 0, 0, 0.5));   // darkens the track behind
        root.getChildren().addAll(dim, popup);

        popup.setScaleX(0.3);
        popup.setScaleY(0.3);
        ScaleTransition pop = new ScaleTransition(Duration.millis(380), popup);
        pop.setToX(1);
        pop.setToY(1);
        pop.play();
    }

    // --------------------------------------------------------------- drawing
    private void draw() {
        gc.clearRect(0, 0, W, H);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);

        drawObjects();
        if (debug) drawCheckpoints();
        for (int i = 0; i < 2; i++) {
            drawVehicle(i, Color.web(PLAYER_HEX[i]));
        }
        particles.draw(gc);
        for (int i = 0; i < 2; i++) {
            Vehicle v = engine.getVehicle(i);
            gc.setFont(Font.font("Arial", FontWeight.BOLD, 13));
            gc.setStroke(Color.rgb(0, 0, 0, 0.7));
            gc.setLineWidth(3);
            gc.strokeText("P" + (i + 1), v.getX(), v.getY() - 28);
            gc.setFill(Color.web(PLAYER_HEX[i]).brighter());
            gc.fillText("P" + (i + 1), v.getX(), v.getY() - 28);
        }
    }

    private void drawObjects() {
        double t = System.nanoTime() / 1_000_000_000.0;
        for (TrackObject obj : engine.getTrack().getObjects()) {
            if (!obj.isActive()) continue;
            double x = obj.getCenterX(), y = obj.getCenterY();
            double w = obj.getWidth(), h = obj.getHeight();
            switch (obj.getKind()) {            // drawing only; the game rules never do this
                case "OBSTACLE" -> {
                    gc.setFill(Color.rgb(0, 0, 0, 0.3));
                    gc.fillOval(x - w / 2 + 3, y - h / 2 + 4, w, h);
                    gc.setFill(new RadialGradient(0, 0, x - 4, y - 4, w * 0.7, false, CycleMethod.NO_CYCLE,
                            new Stop(0, Color.web("#ffb347")), new Stop(1, Color.web("#e8590c"))));
                    gc.fillOval(x - w / 2, y - h / 2, w, h);
                    gc.setFill(Color.WHITE);
                    gc.fillOval(x - w / 3, y - h / 3, w * 0.66, h * 0.66);
                    gc.setFill(Color.web("#e8590c"));
                    gc.fillOval(x - w / 6, y - h / 6, w / 3, h / 3);
                }
                case "BOOST" -> {
                    double pulse = 0.75 + 0.25 * Math.sin(t * 6);
                    gc.setFill(Color.rgb(0, 210, 255, 0.25 * pulse));
                    gc.fillRoundRect(x - w / 2 - 7, y - h / 2 - 7, w + 14, h + 14, 20, 20);
                    gc.setFill(new LinearGradient(0, y - h / 2, 0, y + h / 2, false, CycleMethod.NO_CYCLE,
                            new Stop(0, Color.web("#5eeaff")), new Stop(1, Color.web("#0a8dff"))));
                    gc.fillRoundRect(x - w / 2, y - h / 2, w, h, 12, 12);
                    gc.setFill(Color.rgb(255, 255, 255, pulse));
                    gc.setFont(Font.font("Arial", FontWeight.BOLD, 22));
                    gc.fillText(">>>", x, y);
                }
                case "OIL" -> {
                    double shimmer = 0.3 + 0.15 * Math.sin(t * 3 + x);
                    gc.setFill(Color.rgb(8, 8, 12, 0.92));
                    gc.fillOval(x - w / 2, y - h / 2, w, h);
                    gc.setFill(Color.rgb(140, 80, 255, shimmer));
                    gc.fillOval(x - w / 4, y - h / 3, w / 2.5, h / 4);
                    gc.setFill(Color.rgb(0, 220, 160, shimmer * 0.7));
                    gc.fillOval(x + w / 12, y, w / 3, h / 5);
                }
                default -> { }
            }
        }
    }

    private void drawCheckpoints() {
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        int i = 1;
        for (Rect cp : engine.getTrack().getCheckpoints()) {
            gc.setFill(Color.rgb(255, 255, 0, 0.25));
            gc.fillRect(cp.getX(), cp.getY(), cp.getWidth(), cp.getHeight());
            gc.setStroke(Color.YELLOW);
            gc.setLineWidth(2);
            gc.strokeRect(cp.getX(), cp.getY(), cp.getWidth(), cp.getHeight());
            gc.setFill(Color.YELLOW);
            gc.fillText("CP" + i++, cp.getX() + cp.getWidth() / 2, cp.getY() + cp.getHeight() / 2);
        }
    }

    private void drawVehicle(int i, Color color) {
        Vehicle v = engine.getVehicle(i);
        double len = v.getLength(), wid = v.getWidth();
        double spin = v.isSliding() ? v.getOilTimeLeft() * 720 : 0;     // oil: the car visually spins
        double angle = v.getHeading() + spin;                           // the shape rotates (bonus)
        boolean braking = engine.getInput(i).isBrake();

        gc.save();                                                      // shadow
        gc.translate(v.getX() + 4, v.getY() + 5);
        gc.rotate(angle);
        VehicleRenderer.drawShadow(gc, len, wid);
        gc.restore();

        gc.save();                                                      // headlight beam
        gc.translate(v.getX(), v.getY());
        gc.rotate(v.getHeading());
        gc.setFill(new LinearGradient(len / 2, 0, len / 2 + 140, 0, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 244, 180, 0.30)), new Stop(1, Color.rgb(255, 244, 180, 0))));
        gc.fillPolygon(new double[]{len / 2, len / 2 + 140, len / 2 + 140, len / 2},
                       new double[]{-wid * 0.35, -wid * 1.8, wid * 1.8, wid * 0.35}, 4);
        gc.restore();

        gc.save();                                                      // the vehicle itself
        gc.translate(v.getX(), v.getY());
        gc.rotate(angle);
        VehicleRenderer.draw(gc, v.getName(), len, wid, color, braking);
        gc.restore();
    }
}
