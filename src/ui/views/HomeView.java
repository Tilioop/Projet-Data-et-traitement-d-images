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

    private final VBox root;
    private final ImageView imageView;
    private final Label dropMainLabel;
    private final Label dropSubLabel;
    private final Button btnIdentifier;
    private File selectedFile;

    public HomeView(Window owner, Consumer<File> onIdentifier) {

        // ── Badge "Analyse par Eigenfaces – PCA" (width fixe) ────────
        Label badgeIcon = new Label("📊");
        badgeIcon.setStyle("-fx-font-size: 11px;");

        Label badgeText = new Label("Analyse par Eigenfaces");
        badgeText.getStyleClass().add("badge-text");

        Label pcaTag = new Label("PCA");
        pcaTag.getStyleClass().add("badge-tag");

        HBox algoBadge = new HBox(6, badgeIcon, badgeText, pcaTag);
        algoBadge.setAlignment(Pos.CENTER);
        algoBadge.getStyleClass().add("algo-badge");
        algoBadge.setMaxWidth(240);   // ← largeur fixe : ne s'étire plus
        algoBadge.setPrefWidth(240);

        // ── Titre principal ──────────────────────────────────────────
        Label titleLabel = new Label("Identifier un visage");
        titleLabel.getStyleClass().add("home-title");

        Label subLabel = new Label("Déposez une photo pour la comparer aux visages de la base de référence");
        subLabel.getStyleClass().add("home-sub");

        // ── Icône upload (bouton rond turquoise) ─────────────────────
        Label uploadArrow = new Label("↑");
        uploadArrow.getStyleClass().add("upload-arrow");

        StackPane uploadIconBtn = new StackPane(uploadArrow);
        uploadIconBtn.getStyleClass().add("upload-icon-btn");
        uploadIconBtn.setPrefSize(56, 56);
        uploadIconBtn.setMaxSize(56, 56);

        // ── Texte drag & drop ────────────────────────────────────────
        dropMainLabel = new Label("Glissez-déposez votre image ici");
        dropMainLabel.getStyleClass().add("drop-main-label");

        dropSubLabel = new Label("ou cliquez pour parcourir vos fichiers");
        dropSubLabel.getStyleClass().add("drop-sub-label");

        // ── Preview image ────────────────────────────────────────────
        imageView = new ImageView();
        imageView.setFitWidth(280);
        imageView.setFitHeight(160);
        imageView.setPreserveRatio(true);
        imageView.setVisible(false);
        Rectangle clip = new Rectangle(280, 160);
        clip.setArcWidth(12);
        clip.setArcHeight(12);
        imageView.setClip(clip);

        // ── Bouton "Sélectionner un fichier" ────────────────────────
        Button btnParcourir = new Button("Sélectionner un fichier");
        btnParcourir.getStyleClass().add("btn-select");
        btnParcourir.setOnAction(e -> {
            File f = openFileChooser(owner);
            if (f != null) loadFile(f);
        });

        // ── Contraintes (bas de carte) ───────────────────────────────
        Label hintFormat = new Label("🖼  PNG, JPG · max 5 Mo");
        hintFormat.getStyleClass().add("drop-hint");

        Label hintFace = new Label("Visage de face, bien éclairé");
        hintFace.getStyleClass().add("drop-hint");

        Region hintSpacer = new Region();
        HBox.setHgrow(hintSpacer, Priority.ALWAYS);

        HBox hintsRow = new HBox(16, hintFormat, hintSpacer, hintFace);
        hintsRow.setAlignment(Pos.CENTER);

        // ── Contenu interne de la drop zone ─────────────────────────
        VBox dropInner = new VBox(12, uploadIconBtn, dropMainLabel,
                                      dropSubLabel, imageView, btnParcourir);
        dropInner.setAlignment(Pos.CENTER);

        VBox dropCard = new VBox(16, dropInner, hintsRow);
        dropCard.setAlignment(Pos.CENTER);
        dropCard.setPadding(new Insets(36, 40, 20, 40));
        dropCard.getStyleClass().add("drop-card");
        dropCard.setPrefWidth(560);
        dropCard.setMaxWidth(560);
        dropCard.setPrefHeight(300);

        // ── Drag & drop handlers ─────────────────────────────────────
        dropCard.setOnDragOver(e -> {
            if (e.getDragboard().hasFiles()) e.acceptTransferModes(TransferMode.COPY);
            e.consume();
        });
        dropCard.setOnDragDropped(e -> {
            Dragboard db = e.getDragboard();
            if (db.hasFiles()) loadFile(db.getFiles().get(0));
            e.setDropCompleted(db.hasFiles());
            e.consume();
        });

        // ── Bouton Identifier (visible après sélection) ──────────────
        btnIdentifier = new Button("Identifier ce visage  →");
        btnIdentifier.getStyleClass().add("btn-identifier");
        btnIdentifier.setDisable(true);
        btnIdentifier.setVisible(false);
        btnIdentifier.setManaged(false);
        btnIdentifier.setOnAction(e -> onIdentifier.accept(selectedFile));

        // ── Assemblage final (sans section exemples) ─────────────────
        root = new VBox(18, algoBadge, titleLabel, subLabel,
                            dropCard, btnIdentifier);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(30, 40, 30, 40));
        root.getStyleClass().add("home-view");
    }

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