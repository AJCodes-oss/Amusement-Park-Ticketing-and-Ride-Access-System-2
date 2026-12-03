package mikayan.ui;

import java.util.EnumMap;
import java.util.List;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.binding.DoubleBinding;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

public final class MikayanController {
    private enum Screen { TICKETS, WALLET, GATE, QUEUES, REPORTS }

    private static final double DRAWER_WIDTH = 272;
    private static final PseudoClass COMPACT = PseudoClass.getPseudoClass("compact");
    private final EnumMap<Screen, VBox> views = new EnumMap<>(Screen.class);
    private final EnumMap<Screen, ToggleButton> links = new EnumMap<>(Screen.class);

    @FXML private BorderPane root;
    @FXML private StackPane body, page, brandIcon;
    @FXML private VBox drawer, saveNotice;
    @FXML private Region drawerSpace, backdrop;
    @FXML private ScrollPane scroll;
    @FXML private Button menuButton, retrySave;
    @FXML private ToggleButton themeButton, tickets, wallet, gate, queues, reports;
    @FXML private Label saveMessage;

    private BooleanBinding overlay;
    private TranslateTransition slide;
    private ParallelTransition pageMotion;
    private boolean drawerOpen;
    private Screen active;

    public void connect(ParkSession session, Scene scene) {
        BooleanBinding portrait = scene.heightProperty().greaterThanOrEqualTo(scene.widthProperty());
        overlay = portrait.or(scene.widthProperty().lessThan(880));
        OperationsPane operations = new OperationsPane(session, portrait);
        views.put(Screen.TICKETS, new TicketPane(session, portrait, this::showWallet, this::showGate));
        views.put(Screen.WALLET, operations.wallet());
        views.put(Screen.GATE, operations.gate());
        views.put(Screen.QUEUES, operations.queues());
        views.put(Screen.REPORTS, new ReportsPane(session, portrait));

        links.put(Screen.TICKETS, tickets);
        links.put(Screen.WALLET, wallet);
        links.put(Screen.GATE, gate);
        links.put(Screen.QUEUES, queues);
        links.put(Screen.REPORTS, reports);
        links.values().forEach(Motion::button);
        Motion.button(menuButton);
        Motion.button(themeButton);
        Motion.button(retrySave);
        themeButton.setGraphic(themeSwitch());
        brandIcon.getChildren().add(wheel());
        brandIcon.visibleProperty().bind(root.widthProperty().greaterThanOrEqualTo(420));
        brandIcon.managedProperty().bind(brandIcon.visibleProperty());
        root.widthProperty().addListener((obs, before, width) ->
                root.pseudoClassStateChanged(COMPACT, width.doubleValue() < 610));

        saveMessage.textProperty().bind(session.saveErrorProperty());
        saveNotice.visibleProperty().bind(saveMessage.textProperty().isNotEmpty());
        saveNotice.managedProperty().bind(saveNotice.visibleProperty());
        retrySave.setOnAction(event -> session.save());

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(body.widthProperty());
        clip.heightProperty().bind(body.heightProperty());
        body.setClip(clip);
        drawer.setTranslateX(-DRAWER_WIDTH);
        slide = new TranslateTransition(Duration.millis(310), drawer);
        slide.setInterpolator(Motion.EASE);
        DoubleBinding visibleWidth = Bindings.createDoubleBinding(
                () -> Math.clamp(DRAWER_WIDTH + drawer.getTranslateX(), 0, DRAWER_WIDTH),
                drawer.translateXProperty());
        drawerSpace.prefWidthProperty().bind(Bindings.when(overlay).then(0.0).otherwise(visibleWidth));
        drawerSpace.minWidthProperty().bind(drawerSpace.prefWidthProperty());
        backdrop.opacityProperty().bind(visibleWidth.divide(DRAWER_WIDTH));
        backdrop.visibleProperty().bind(overlay.and(drawer.visibleProperty()));
        root.addEventFilter(KeyEvent.KEY_PRESSED, this::handleDrawerKeys);
        show(Screen.TICKETS);
    }

    public ToggleButton themeToggle() {
        return themeButton;
    }

    @FXML private void toggleDrawer() { setDrawerOpen(!drawerOpen); }
    @FXML private void dismissDrawer() { setDrawerOpen(false); }
    @FXML private void showTickets() { show(Screen.TICKETS); }
    @FXML private void showWallet() { show(Screen.WALLET); }
    @FXML private void showGate() { show(Screen.GATE); }
    @FXML private void showQueues() { show(Screen.QUEUES); }
    @FXML private void showReports() { show(Screen.REPORTS); }

    private void setDrawerOpen(boolean open) {
        if (drawerOpen == open) {
            return;
        }
        drawerOpen = open;
        double current = drawer.getTranslateX();
        slide.stop();
        drawer.setVisible(true);
        menuButton.setAccessibleText(open ? "Close navigation" : "Open navigation");
        if (open) {
            links.get(active).requestFocus();
        } else {
            menuButton.requestFocus();
        }
        slide.setFromX(current);
        slide.setToX(open ? 0 : -DRAWER_WIDTH);
        slide.setOnFinished(event -> drawer.setVisible(drawerOpen));
        slide.playFromStart();
    }

    private void handleDrawerKeys(KeyEvent event) {
        if (!drawerOpen) {
            return;
        }
        if (event.getCode() == KeyCode.ESCAPE) {
            setDrawerOpen(false);
            event.consume();
        } else if (overlay.get() && event.getCode() == KeyCode.TAB) {
            var items = List.of(menuButton, tickets, wallet, gate, queues, reports, themeButton);
            int index = items.indexOf(root.getScene().getFocusOwner());
            int offset = event.isShiftDown() ? -1 : 1;
            items.get(Math.floorMod(index + offset, items.size())).requestFocus();
            event.consume();
        }
    }

    private void show(Screen screen) {
        links.get(screen).setSelected(true);
        if (active != screen) {
            if (pageMotion != null) {
                pageMotion.stop();
            }
            active = screen;
            page.getChildren().setAll(views.get(screen));
            scroll.setVvalue(0);
            FadeTransition fade = new FadeTransition(Duration.millis(185), page);
            fade.setFromValue(0.72);
            fade.setToValue(1);
            ScaleTransition scale = new ScaleTransition(Duration.millis(210), page);
            scale.setFromX(0.992);
            scale.setFromY(0.992);
            scale.setToX(1);
            scale.setToY(1);
            scale.setInterpolator(Motion.EASE);
            pageMotion = new ParallelTransition(fade, scale);
            pageMotion.play();
        }
        if (overlay.get()) {
            setDrawerOpen(false);
        }
    }

    private StackPane themeSwitch() {
        Circle thumb = new Circle(5);
        thumb.getStyleClass().add("switch-thumb");
        StackPane track = new StackPane(thumb);
        track.getStyleClass().add("switch-track");
        track.setPadding(new Insets(0, 3, 0, 3));
        track.setAlignment(Pos.CENTER_LEFT);
        themeButton.selectedProperty().addListener((obs, before, dark) ->
                track.setAlignment(dark ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT));
        return track;
    }

    private static Group wheel() {
        Circle rim = new Circle(12, 10, 8);
        rim.getStyleClass().add("logo-rim");
        Group wheel = new Group(rim);
        for (int angle = 0; angle < 360; angle += 60) {
            double radians = Math.toRadians(angle);
            wheel.getChildren().add(logoLine(12, 10, 12 + 8 * Math.cos(radians), 10 + 8 * Math.sin(radians)));
        }
        wheel.getChildren().addAll(logoLine(12, 10, 6, 23), logoLine(12, 10, 18, 23), logoLine(5, 23, 19, 23));
        return wheel;
    }

    private static Line logoLine(double x1, double y1, double x2, double y2) {
        Line line = new Line(x1, y1, x2, y2);
        line.getStyleClass().add("logo-line");
        return line;
    }
}
