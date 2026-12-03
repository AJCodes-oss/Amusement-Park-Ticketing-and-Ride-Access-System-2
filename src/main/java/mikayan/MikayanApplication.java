package mikayan;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;
import javafx.util.Duration;
import mikayan.ui.ParkSession;
import mikayan.ui.MikayanController;

public final class MikayanApplication extends Application {
    private static final String BASE = stylesheet("base.css");
    private static final String LIGHT = stylesheet("light.css");
    private static final String DARK = stylesheet("dark.css");

    @Override
    public void start(Stage stage) {
        Path saveFile = Path.of("parkdata.ser").toAbsolutePath();
        ParkSession session;
        try {
            session = new ParkSession(saveFile);
        } catch (IOException ex) {
            Alert failed = new Alert(Alert.AlertType.ERROR);
            failed.setTitle("Mikayan");
            failed.setHeaderText("The park data could not be opened");
            failed.setContentText(saveFile + "\n\n" + ex.getMessage());
            style(failed, false);
            failed.showAndWait();
            return;
        }

        FXMLLoader loader = new FXMLLoader(MikayanApplication.class.getResource("/mikayan/main.fxml"));
        Parent root;
        try {
            root = loader.load();
        } catch (IOException ex) {
            throw new IllegalStateException("Could not load the Mikayan interface.", ex);
        }
        MikayanController controller = loader.getController();
        Scene scene = new Scene(root, 1100, 860);
        scene.getStylesheets().setAll(BASE, LIGHT);
        controller.connect(session, scene);
        controller.themeToggle().selectedProperty().addListener((obs, before, dark) ->
                scene.getStylesheets().setAll(BASE, dark ? DARK : LIGHT));

        stage.setTitle("Mikayan · Park ticketing");
        stage.setMinWidth(348);
        stage.setMinHeight(400);
        stage.setResizable(true);
        stage.setScene(scene);
        stage.setOnCloseRequest(event -> {
            if (!session.save() && !confirmDiscard(stage, controller.themeToggle().isSelected())) {
                event.consume();
            }
        });
        Timeline clock = new Timeline(new KeyFrame(Duration.minutes(1), event -> session.refreshParkDate()));
        clock.setCycleCount(Timeline.INDEFINITE);
        stage.setOnHidden(event -> clock.stop());
        stage.show();
        clock.play();
    }

    private static boolean confirmDiscard(Stage owner, boolean dark) {
        ButtonType discard = new ButtonType("Close without saving", ButtonBar.ButtonData.OTHER);
        ButtonType stay = new ButtonType("Keep open", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.WARNING,
                "Keep Mikayan open to retry saving your changes.", stay, discard);
        alert.initOwner(owner);
        alert.setTitle("Mikayan");
        alert.setHeaderText("Some changes are unsaved");
        style(alert, dark);
        return alert.showAndWait().filter(discard::equals).isPresent();
    }

    private static void style(Alert alert, boolean dark) {
        alert.getDialogPane().getStylesheets().setAll(BASE, dark ? DARK : LIGHT);
    }

    private static String stylesheet(String file) {
        return Objects.requireNonNull(MikayanApplication.class.getResource("/mikayan/" + file),
                "Missing stylesheet " + file).toExternalForm();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
