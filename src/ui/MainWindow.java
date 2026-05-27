package ui;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import app.Person;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import ui.components.FooterBar;
import ui.components.NavBar;
import ui.views.DatabaseView;
import ui.views.HomeView;
import ui.views.ResultView;

public class MainWindow {

    private final Stage stage;
    private final BorderPane root;
    private final NavBar navBar;

    // Remplacer par un vrai DataSet une fois le backend prêt
    private final List<Person> people = new ArrayList<>();

    public MainWindow(Stage stage) {
        this.stage = stage;
        this.root  = new BorderPane();

        navBar = new NavBar(this::showHomeView, this::showDatabaseView);
        root.setTop(navBar.getRoot());
        root.setBottom(new FooterBar().getRoot());

        Scene scene = new Scene(root, 900, 600);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        stage.setTitle("Reconnaissance Faciale");
        stage.setScene(scene);

        showHomeView();
    }

    public void show() {
        stage.show();
    }

    private void showHomeView() {
        navBar.setActiveComparer();
        root.setCenter(new HomeView(stage, this::onImageSelected).getRoot());
    }

    private void showDatabaseView() {
        navBar.setActiveDatabase();
        root.setCenter(new DatabaseView(people).getRoot());
    }

    private void onImageSelected(File file) {
        System.out.println("Image sélectionnée : " + file.getAbsolutePath());
        navBar.setActiveComparer();
        root.setCenter(new ResultView(file).getRoot());
    }
}
