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
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.stage.Window;

/**
 * Home view displaying an image drop zone (drag-and-drop or file selection).
 * The user submits a photo to analyse; the {@code onIdentifier} callback is
 * triggered when the user confirms their choice.
 */
public class HomeView {

    // ── Fields ─────────────────────────────────────────────────────

    private final VBox      root;
    private final Button    btnIdentifier;
    private ImageView imageView;
    private Label     dropMainLabel;
    private Label     dropSubLabel;
    private File selectedFile;

    // ── Constructor ────────────────────────────────────────────────

    /**
     * Builds the home view.
     *
     * @param owner        the parent window used for file selection dialogs
     * @param onIdentifier callback called with the image file chosen by the user
     */
    public HomeView(Window owner, Consumer<File> onIdentifier) {
        HBox algoBadge   = buildAlgoBadge();
        HBox hintsRow    = buildHintsRow();
        VBox dropCard    = buildDropCard(owner, hintsRow);

        Label titleLabel = new Label("Identifier un visage");
        titleLabel.getStyleClass().add("home-title");

        Label subLabel = new Label("Déposez une photo pour la comparer aux visages de la base de référence");
        subLabel.getStyleClass().add("home-sub");

        btnIdentifier = new Button("Identifier ce visage  →");
        btnIdentifier.getStyleClass().add("btn-identifier");
        btnIdentifier.setDisable(true);
        btnIdentifier.setVisible(false);
        btnIdentifier.setManaged(false);
        btnIdentifier.setOnAction(e -> onIdentifier.accept(selectedFile));

        root = new VBox(18, algoBadge, titleLabel, subLabel, dropCard, btnIdentifier);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(30, 40, 30, 40));
        root.getStyleClass().add("home-view");
    }

    // ── Public API ─────────────────────────────────────────────────

    /** Returns the root JavaFX node of this view. */
    public Node getRoot() { return root; }

    // ── Private — builders ─────────────────────────────────────────

    private static HBox buildAlgoBadge() {
        Label icon = new Label("📊");
        icon.setStyle("-fx-font-size: 11px;");

        Label text = new Label("Analyse par Eigenfaces");
        text.getStyleClass().add("badge-text");

        Label tag = new Label("PCA");
        tag.getStyleClass().add("badge-tag");

        HBox badge = new HBox(6, icon, text, tag);
        badge.setAlignment(Pos.CENTER);
        badge.getStyleClass().add("algo-badge");
        badge.setMaxWidth(240);
        badge.setPrefWidth(240);
        return badge;
    }

    private static HBox buildHintsRow() {
        Label hintFormat = new Label("🖼  PNG, JPG · max 5 Mo");
        hintFormat.getStyleClass().add("drop-hint");

        Label hintFace = new Label("Visage de face, bien éclairé");
        hintFace.getStyleClass().add("drop-hint");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(16, hintFormat, spacer, hintFace);
        row.setAlignment(Pos.CENTER);
        return row;
    }

    private VBox buildDropCard(Window owner, HBox hintsRow) {
        Label uploadArrow = new Label("↑");
        uploadArrow.getStyleClass().add("upload-arrow");

        StackPane uploadIcon = new StackPane(uploadArrow);
        uploadIcon.getStyleClass().add("upload-icon-btn");
        uploadIcon.setPrefSize(56, 56);
        uploadIcon.setMaxSize(56, 56);

        dropMainLabel = new Label("Glissez-déposez votre image ici");
        dropMainLabel.getStyleClass().add("drop-main-label");

        dropSubLabel = new Label("ou cliquez pour parcourir vos fichiers");
        dropSubLabel.getStyleClass().add("drop-sub-label");

        imageView = new ImageView();
        imageView.setFitWidth(280);
        imageView.setFitHeight(160);
        imageView.setPreserveRatio(true);
        imageView.setVisible(false);
        Rectangle clip = new Rectangle(280, 160);
        clip.setArcWidth(12);
        clip.setArcHeight(12);
        imageView.setClip(clip);

        Button btnParcourir = new Button("Sélectionner un fichier");
        btnParcourir.getStyleClass().add("btn-select");
        btnParcourir.setOnAction(e -> { File f = openFileChooser(owner); if (f != null) loadFile(f); });

        VBox dropInner = new VBox(12, uploadIcon, dropMainLabel, dropSubLabel, imageView, btnParcourir);
        dropInner.setAlignment(Pos.CENTER);

        VBox card = new VBox(16, dropInner, hintsRow);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(36, 40, 20, 40));
        card.getStyleClass().add("drop-card");
        card.setPrefWidth(560);
        card.setMaxWidth(560);
        card.setPrefHeight(300);

        card.setOnDragOver(e -> {
            if (e.getDragboard().hasFiles()) e.acceptTransferModes(TransferMode.COPY);
            e.consume();
        });
        card.setOnDragDropped(e -> {
            Dragboard db = e.getDragboard();
            if (db.hasFiles()) loadFile(db.getFiles().get(0));
            e.setDropCompleted(db.hasFiles());
            e.consume();
        });

        return card;
    }

    // ── Private — interaction ──────────────────────────────────────

    private void loadFile(File file) {
        selectedFile = file;
        imageView.setImage(new Image(file.toURI().toString()));
        imageView.setVisible(true);
        dropMainLabel.setVisible(false);
        dropMainLabel.setManaged(false);
        dropSubLabel.setVisible(false);
        dropSubLabel.setManaged(false);
        btnIdentifier.setDisable(false);
        btnIdentifier.setVisible(true);
        btnIdentifier.setManaged(true);
    }

    private static File openFileChooser(Window owner) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choisir une image");
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.pgm")
        );
        return chooser.showOpenDialog(owner);
    }
}
