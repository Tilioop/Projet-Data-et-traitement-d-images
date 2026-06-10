import javafx.application.Application;
import javafx.stage.Stage;
import ui.MainWindow;

/**
 * JavaFX entry point of the facial recognition application.
 * Instantiates {@link ui.MainWindow} and delegates window initialisation to it.
 */
public class MainUI extends Application {

    /**
     * Creates and displays the main application window.
     *
     * @param primaryStage the JavaFX stage provided by the runtime
     */
    @Override
    public void start(Stage primaryStage) {
        new MainWindow(primaryStage).show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
