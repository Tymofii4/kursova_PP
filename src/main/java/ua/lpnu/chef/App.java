package ua.lpnu.chef;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;

/**
 * Main entry point for the JavaFX application lifecycle.
 * Manages the primary stage and initialization of the GUI.
 */
public class App extends Application {
    private static final Logger logger = LoggerFactory.getLogger(App.class);

    @Override
    public void start(Stage primaryStage) {
        try {
            logger.info("Initializing JavaFX application window...");

            // Load the FXML view layout from resources
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ua/lpnu/chef/gui/main_view.fxml"));
            Parent root = loader.load();

            // Set up the visual canvas (Scene) with resolution boundaries
            Scene scene = new Scene(root, 1024, 768);

            // Configure the operating system window (Stage)
            primaryStage.setTitle("Chef Salad Manager - LPNU Coursework");
            primaryStage.setScene(scene);
            primaryStage.setMinWidth(800);
            primaryStage.setMinHeight(600);

            // Render the window on screen
            primaryStage.show();
            logger.info("Main application window displayed successfully.");

        } catch (IOException e) {
            logger.error("Critical error while loading FXML interface: {}", e.getMessage());
        }
    }

    public static void main(String[] args) {
        // Triggers the background JavaFX runtime system
        launch(args);
    }
}