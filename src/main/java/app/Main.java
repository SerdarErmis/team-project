package app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {
    private AppBuilder builder;

    @Override
    public void start(Stage stage) {
        builder = new AppBuilder();
        boolean started = false;
        try {
            Scene scene = new Scene(builder.build(), 1100, 740);
            scene.getStylesheets().add(Main.class.getResource("/styles/watchlist.css").toExternalForm());
            stage.setScene(scene);
            stage.setTitle("Agriberg Terminal");
            stage.show();
            started = true;
        } finally {
            if (!started) {
                builder.close();
            }
        }
    }

    @Override
    public void stop() {
        if (builder != null) {
            builder.close();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
