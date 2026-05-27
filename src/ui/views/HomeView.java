package ui.views;

import java.io.File;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

public class HomeView {

    private final VBox root;
    private final ImageView imageView;
    private final Label dropLabel;
    private final Button btnIdentifier;
    private File selectedFile;

    public HomeView(Window owner, Consumer<File> onIdentifier) {
        imageView = new ImageView();
        imageView.setFitWidth(380);
        imageView.setFitHeight(230);
        imageView.setPreserveRatio(true);

        dropLabel = new Label("Glisser une image ici");
        dropLabel.getStyleClass().add("drop-label");

        StackPane dropZone = new StackPane(dropLabel, imageView);
        dropZone.setPrefSize(420, 260);
        dropZone.getStyleClass().add("drop-zone");

        dropZone.setOnDragOver(e -> {
            if (e.getDragboard().hasFiles()) e.acceptTransferModes(TransferMode.COPY);
            e.consume();
        });
        dropZone.setOnDragDropped(e -> {
            Dragboard db = e.getDragboard();
            if (db.hasFiles()) loadFile(db.getFiles().get(0));
            e.setDropCompleted(db.hasFiles());
            e.consume();
        });

        Button btnParcourir = new Button("Parcourir...");
        btnParcourir.getStyleClass().add("btn-parcourir");
        btnParcourir.setOnAction(e -> {
            File f = openFileChooser(owner);
            if (f != null) loadFile(f);
        });

        btnIdentifier = new Button("Identifier");
        btnIdentifier.getStyleClass().add("btn-identifier");
        btnIdentifier.setDisable(true);
        btnIdentifier.setOnAction(e -> onIdentifier.accept(selectedFile));

        root = new VBox(16, dropZone, btnParcourir, btnIdentifier);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(40));
        root.getStyleClass().add("home-view");
    }

    private void loadFile(File file) {
        selectedFile = file;
        imageView.setImage(new Image(file.toURI().toString()));
        dropLabel.setVisible(false);
        btnIdentifier.setDisable(false);
    }

    private File openFileChooser(Window owner) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choisir une image");
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.pgm")
        );
        return chooser.showOpenDialog(owner);
    }

    public Node getRoot() { return root; }
}
