package ui.views;

import java.util.List;

import app.Person;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class DatabaseView {

    private final VBox root;

    public DatabaseView(List<Person> people) {
        Label title = new Label("Base de données");
        title.getStyleClass().add("db-title");

        VBox list = new VBox(8);
        list.setPadding(new Insets(8));
        list.getStyleClass().add("db-list");

        if (people.isEmpty()) {
            Label empty = new Label("Aucune personne dans la base de données.");
            empty.getStyleClass().add("db-empty");
            list.getChildren().add(empty);
        } else {
            for (Person p : people) {
                list.getChildren().add(buildRow(p));
            }
        }

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        root = new VBox(16, title, scroll);
        root.setPadding(new Insets(30));
        root.getStyleClass().add("db-view");
    }

    private HBox buildRow(Person p) {
        Label id = new Label("#" + p.getId());
        id.setMinWidth(50);
        id.getStyleClass().add("db-id");

        Label name = new Label(p.getFirstName() + " " + p.getLastName());
        name.getStyleClass().add("db-name");
        HBox.setHgrow(name, Priority.ALWAYS);

        Label path = new Label(p.getPath());
        path.getStyleClass().add("db-path");

        HBox row = new HBox(20, id, name, path);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 14, 10, 14));
        row.getStyleClass().add("db-row");
        return row;
    }

    public Node getRoot() { return root; }
}
