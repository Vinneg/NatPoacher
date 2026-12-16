package vinneg.natpoacher;

import javafx.application.Application;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.awt.*;
import java.net.URL;
import java.security.NoSuchAlgorithmException;
import java.util.Optional;

import static vinneg.natpoacher.Bobber.SIDE;
import static vinneg.natpoacher.Log.log;

public class Main extends Application {

    private double magniX;
    private double magniY;

    private double mainX;
    private double mainY;

    private ToggleButton start;
    private ToggleButton aim;
    private ToggleButton magnify;
    private Label tar;
    private Button close;

    private Stage slave;
    private Stage magni;
    private Stage over;

    @Override
    public void start(Stage main) {
        var xOffset = 0;
        var yOffset = 0;
        final var screens = Screen.getScreens();
        if (screens.size() > 1) {
            var secOffset = screens.get(1).getVisualBounds();
            xOffset = (int) secOffset.getMinX();
            yOffset = (int) secOffset.getMinY();
        }

        tar = new Label();
        tar.setPrefSize(120, 20);
        tar.setText("%d=T-R=%.2f".formatted(Bobber.threshold, Bobber.ratio));

        ImageView peep = new ImageView();
        peep.setFitWidth(120);
        peep.setFitHeight(120);
        peep.setPreserveRatio(false);

        var overPane = new StackPane();
        overPane.setOpacity(0.05);

        Scene overScene = new Scene(overPane, Color.TRANSPARENT);
        overScene.setFill(Color.TRANSPARENT);

        overScene.addEventFilter(MouseEvent.MOUSE_CLICKED, event -> {
            int x = (int) event.getScreenX();
            int y = (int) event.getScreenY();

            try {
                Robot robot = new Robot();

                magni.hide();
                over.hide();
                magnify.setSelected(false);

                robot.delay(500);

                Optional.of(new java.awt.Rectangle(x - Seeker.R, y - Seeker.R, SIDE, SIDE))
                        .map(robot::createScreenCapture)
                        .map(Bobber::define)
                        .ifPresent(v -> peep.setImage(SwingFXUtils.toFXImage(v, null)));

                Optional.of(Bobber.threshold)
                        .map(v -> Color.color((double) v / 256, v / Bobber.ratio / 256, v / Bobber.ratio / 256))
                        .map(v -> new BackgroundFill(v, CornerRadii.EMPTY, null))
                        .map(Background::new)
                        .ifPresent(tar::setBackground);

                tar.setText("%d=T-R=%.2f".formatted(Bobber.threshold, Bobber.ratio));
            } catch (AWTException _) {
            }
        });

        over = new Stage();
        over.initStyle(StageStyle.TRANSPARENT);
        over.setFullScreen(true);
        over.setAlwaysOnTop(true);
        over.setScene(overScene);

        Optional<String> ext = Optional.of(getClass())
                .map(v -> v.getResource("/style.css"))
                .map(URL::toExternalForm);

        Circle dot = new Circle(SIDE * 2, SIDE * 2, 3, Color.AZURE);
        Rectangle rack = new Rectangle(SIDE, SIDE, SIDE * 2 + 1, SIDE * 2 + 1);
        rack.setFill(null);
        rack.setStroke(Color.AZURE);
        rack.setStrokeWidth(1);

        ImageView img = new ImageView();
        img.setFitWidth(SIDE * 4 + 1);
        img.setFitHeight(SIDE * 4 + 1);
        img.setPreserveRatio(true);

        Pane magniRoot = new Pane();
        magniRoot.setStyle("-fx-border-color: black; -fx-border-width: 1;");
        magniRoot.getChildren().addAll(img, dot, rack);

        Scene magniScene = new Scene(magniRoot, SIDE * 4 + 1, SIDE * 4 + 1);
        ext.ifPresent(magniScene.getStylesheets()::add);

        magni = new Stage(StageStyle.UNDECORATED);
        magni.setScene(magniScene);
        magni.setWidth(SIDE * 4 + 1);
        magni.setHeight(SIDE * 4 + 1);
        magni.setAlwaysOnTop(true);

        magniRoot.setOnMousePressed(e -> {
            magniX = e.getScreenX() - magni.getX();
            magniY = e.getScreenY() - magni.getY();
        });
        magniRoot.setOnMouseDragged(e -> {
            magni.setX(e.getScreenX() - magniX);
            magni.setY(e.getScreenY() - magniY);
        });

        slave = new Stage();
        slave.setTitle("Secondary Window");
        slave.initStyle(StageStyle.UTILITY);
        slave.initOwner(main);
        slave.setX(1370);
        slave.setY(60);
        slave.setOpacity(0.4);
        slave.setWidth(700);
        slave.setHeight(600);

        VBox root = new VBox(10);

        root.setOnMousePressed(e -> {
            mainX = e.getScreenX() - main.getX();
            mainY = e.getScreenY() - main.getY();
        });
        root.setOnMouseDragged(e -> {
            main.setX(e.getScreenX() - mainX);
            main.setY(e.getScreenY() - mainY);
        });

        Label title = new Label("Nat Poacher");
        title.setPrefSize(120, 20);

        start = new ToggleButton("START");
        start.setPrefSize(120, 90);
        start.setOnAction(_ -> {
            if (start.isSelected()) {
                start.setText("STOP");

                int x = (int) slave.getX();
                int y = (int) slave.getY();
                int width = (int) slave.getWidth();
                int height = (int) slave.getHeight();

                log("win %d-%d %d-%d", x, y, width, height);

                try {
                    Worker.start(new Clicker(x, y, width, height), peep, tar);
                } catch (AWTException | NoSuchAlgorithmException ignore) {
                }
            } else {
                start.setText("START");

                Worker.stop();
            }
        });

        aim = new ToggleButton("AIM");
        aim.setPrefSize(120, 40);
        aim.setOnAction(_ -> {
            if (aim.isSelected()) {
                slave.show();
            } else {
                slave.hide();
            }
        });

        magnify = new ToggleButton("MAGNIFY");
        magnify.setPrefSize(120, 40);
        magnify.setOnAction(e -> {
            if (magnify.isSelected()) {
                magni.show();
                over.show();

                try {
                    Magnifier.start(magni, img);
                } catch (AWTException _) {
                    magni.hide();
                    over.hide();
                    Magnifier.stop();
                }
            } else {
                magni.hide();
                over.hide();
                Magnifier.stop();
            }
        });

        close = new Button("close");
        close.setPrefSize(120, 20);
        close.setOnAction(_ -> {
            slave.close();
            magni.close();
            over.close();
            main.close();
            Worker.stop();
            Magnifier.stop();
        });

        root.getChildren().addAll(title, start, aim, peep, tar, magnify, close);

        Scene mainScene = new Scene(root);
        ext.ifPresent(mainScene.getStylesheets()::add);

        main.initStyle(StageStyle.UNDECORATED);
        main.setAlwaysOnTop(true);
        main.setResizable(false);
        main.setX(xOffset + 2400);
        main.setY(yOffset + 300);
        main.setScene(mainScene);

        main.setOnCloseRequest(_ -> Worker.stop());

        main.show();

        Optional.of(Bobber.threshold)
                .map(v -> Color.color((double) v / 256, v / Bobber.ratio / 256, v / Bobber.ratio / 256))
                .map(v -> new BackgroundFill(v, CornerRadii.EMPTY, null))
                .map(Background::new)
                .ifPresent(tar::setBackground);
    }

    @Override
    public void stop() {
        slave.close();
        magni.close();
        over.close();
        Worker.stop();
        Magnifier.stop();
    }

    static void main(String[] args) {
        launch(args);
    }

}
