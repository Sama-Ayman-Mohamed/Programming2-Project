package racing;

import javafx.application.Application;
import javafx.geometry.Rectangle2D;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.transform.Scale;
import javafx.stage.Screen;
import javafx.stage.Stage;
import racing.model.RaceConfig;
import racing.model.RaceEngine;
import racing.model.Track;
import racing.ui.MenuScene;
import racing.ui.RaceScene;

/** Entry point. Only job: switch between the menu scene and the race scene. */
public class Programming2Project extends Application {

    private Stage stage;
    private RaceScene currentRace;
    private MenuScene currentMenu;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        stage.setTitle("Top-Down Racing");
        stage.setResizable(false);
        showMenu();
        stage.show();
    }

    private void showMenu() {
        currentMenu = new MenuScene(this::startRace);
        stage.setScene(makeScene(currentMenu.getRoot()));
    }

    private void startRace(RaceConfig config) {
        if (currentMenu != null) currentMenu.stop();   // stop the menu animation
        RaceEngine engine = new RaceEngine(config);
        currentRace = new RaceScene(engine,
                () -> { currentRace.stop(); startRace(config); },   // Restart
                () -> { currentRace.stop(); showMenu(); });         // Back to Menu
        Scene scene = makeScene(currentRace.getRoot());
        currentRace.attachKeys(scene);
        stage.setScene(scene);
        currentRace.start();
    }

    /** The game is designed for 1200x800; on smaller screens we shrink it to fit. */
    private Scene makeScene(Pane root) {
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        double scale = Math.min(1.0, Math.min((screen.getWidth() - 20) / Track.WIDTH,
                                              (screen.getHeight() - 60) / Track.HEIGHT));
        Group group = new Group(root);
        group.getTransforms().add(new Scale(scale, scale, 0, 0));
        return new Scene(group, Track.WIDTH * scale, Track.HEIGHT * scale, Color.BLACK);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
