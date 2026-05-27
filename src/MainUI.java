import javafx.application.Application;
import javafx.stage.Stage;
import ui.MainWindow;

public class MainUI extends Application {

    @Override
    public void start(Stage primaryStage) {
        new MainWindow(primaryStage).show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
