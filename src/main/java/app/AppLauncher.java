package app;

import javafx.application.Application;

/** Starts the full app with the Run button when JavaFX comes from Maven instead of the JDK. */
public class AppLauncher {
  public static void main(String[] args) {
    Application.launch(Main.class, args);
  }
}