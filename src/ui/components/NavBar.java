package ui.components;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;

public class NavBar {

    private final HBox root;
    private final Button btnComparer;
    private final Button btnDatabase;

    public NavBar(Runnable onComparer, Runnable onDatabase) {
        btnComparer = new Button("Comparer");
        btnDatabase = new Button("Base de données");

        btnComparer.getStyleClass().add("nav-btn");
        btnDatabase.getStyleClass().add("nav-btn");

        btnComparer.setOnAction(e -> { setActive(btnComparer); onComparer.run(); });
        btnDatabase.setOnAction(e -> { setActive(btnDatabase); onDatabase.run(); });

        root = new HBox(16, btnComparer, btnDatabase);
        root.setPadding(new Insets(12, 24, 12, 24));
        root.getStyleClass().add("nav-bar");

        setActive(btnComparer);
    }

    public void setActiveComparer() { setActive(btnComparer); }
    public void setActiveDatabase() { setActive(btnDatabase); }

    private void setActive(Button active) {
        btnComparer.getStyleClass().remove("nav-active");
        btnDatabase.getStyleClass().remove("nav-active");
        active.getStyleClass().add("nav-active");
    }

    public Node getRoot() { return root; }
}
