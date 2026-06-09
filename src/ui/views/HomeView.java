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

public class HomeView {

    // ── Constants ──────────────────────────────────────────────────

    private static final int    ALGO_BADGE_WIDTH   = 240;
    private static final int    UPLOAD_ICON_SIZE   = 56;
    private static final int    PREVIEW_WIDTH      = 280;
    private static final int    PREVIEW_HEIGHT     = 160;
    private static final int    PREVIEW_ARC        = 12;
    private static final int    DROP_CARD_WIDTH    = 560;
    private static final int    DROP_CARD_HEIGHT   = 300;
    private static final int    ROOT_SPACING       = 18;
    private static final int    DROP_INNER_SPACING = 12;
    private static final int    DROP_CARD_SPACING  = 16;
    private static final int    HINTS_SPACING      = 16;

    // ── Fields ─────────────────────────────────────────────────────

    private final VBox      root;
    private final Button    btnIdentifier;
    private ImageView imageView;
    private Label     dropMainLabel;
    private Label     dropSubLabel;
    private File selectedFile;

    // ── Constructor ────────────────────────────────────────────────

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

        root = new VBox(ROOT_SPACING, algoBadge, titleLabel, subLabel, dropCard, btnIdentifier);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(30, 40, 30, 40));
        root.getStyleClass().add("home-view");
    }

    // ── Public API ─────────────────────────────────────────────────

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
        badge.setMaxWidth(ALGO_BADGE_WIDTH);
        badge.setPrefWidth(ALGO_BADGE_WIDTH);
        return badge;
    }

    private static HBox buildHintsRow() {
        Label hintFormat = new Label("🖼  PNG, JPG · max 5 Mo");
        hintFormat.getStyleClass().add("drop-hint");

        Label hintFace = new Label("Visage de face, bien éclairé");
        hintFace.getStyleClass().add("drop-hint");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(HINTS_SPACING, hintFormat, spacer, hintFace);
        row.setAlignment(Pos.CENTER);
        return row;
    }

    private VBox buildDropCard(Window owner, HBox hintsRow) {
        Label uploadArrow = new Label("↑");
        uploadArrow.getStyleClass().add("upload-arrow");

        StackPane uploadIcon = new StackPane(uploadArrow);
        uploadIcon.getStyleClass().add("upload-icon-btn");
        uploadIcon.setPrefSize(UPLOAD_ICON_SIZE, UPLOAD_ICON_SIZE);
        uploadIcon.setMaxSize(UPLOAD_ICON_SIZE, UPLOAD_ICON_SIZE);

        dropMainLabel = new Label("Glissez-déposez votre image ici");
        dropMainLabel.getStyleClass().add("drop-main-label");

        dropSubLabel = new Label("ou cliquez pour parcourir vos fichiers");
        dropSubLabel.getStyleClass().add("drop-sub-label");

        imageView = new ImageView();
        imageView.setFitWidth(PREVIEW_WIDTH);
        imageView.setFitHeight(PREVIEW_HEIGHT);
        imageView.setPreserveRatio(true);
        imageView.setVisible(false);
        Rectangle clip = new Rectangle(PREVIEW_WIDTH, PREVIEW_HEIGHT);
        clip.setArcWidth(PREVIEW_ARC);
        clip.setArcHeight(PREVIEW_ARC);
        imageView.setClip(clip);

        Button btnParcourir = new Button("Sélectionner un fichier");
        btnParcourir.getStyleClass().add("btn-select");
        btnParcourir.setOnAction(e -> { File f = openFileChooser(owner); if (f != null) loadFile(f); });

        VBox dropInner = new VBox(DROP_INNER_SPACING, uploadIcon, dropMainLabel, dropSubLabel, imageView, btnParcourir);
        dropInner.setAlignment(Pos.CENTER);

        VBox card = new VBox(DROP_CARD_SPACING, dropInner, hintsRow);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(36, 40, 20, 40));
        card.getStyleClass().add("drop-card");
        card.setPrefWidth(DROP_CARD_WIDTH);
        card.setMaxWidth(DROP_CARD_WIDTH);
        card.setPrefHeight(DROP_CARD_HEIGHT);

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