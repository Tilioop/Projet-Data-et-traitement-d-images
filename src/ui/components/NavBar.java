package ui.components;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

public class NavBar {

    private final HBox root;
    private final Button btnComparer;
    private final Button btnDatabase;
    private final Label countTxt;

    public NavBar(Runnable onComparer, Runnable onDatabase) {

        // ── Logo (deux cercles imbriqués) ────────────────────────────
        Circle outerCircle = new Circle(12);
        outerCircle.getStyleClass().add("logo-outer");

        Circle innerCircle = new Circle(12);
        innerCircle.getStyleClass().add("logo-inner");
        innerCircle.setTranslateX(-8);
        innerCircle.setTranslateY(-8);

        StackPane logo = new StackPane(outerCircle, innerCircle);
        logo.setPrefSize(28, 28);
        logo.setMaxSize(28, 28);

        // ── Textes marque ────────────────────────────────────────────
        Label brandTitle = new Label("Reconnaissance Faciale ");
        brandTitle.getStyleClass().add("nav-brand-title");

        Label pcaSuffix = new Label("- PCA");
        pcaSuffix.getStyleClass().add("nav-brand-pca");

        HBox titleRow = new HBox(0, brandTitle, pcaSuffix);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label brandSub = new Label("CY Cergy Paris Université");
        brandSub.getStyleClass().add("nav-brand-sub");

        VBox brandText = new VBox(1, titleRow, brandSub);

        HBox brand = new HBox(8, logo, brandText);
        brand.setAlignment(Pos.CENTER_LEFT);

        // ── Boutons navigation (pills) ───────────────────────────────
        btnComparer  = new Button("⇅  Comparer");
        btnDatabase  = new Button("☰  Base de données");

        btnComparer.getStyleClass().add("nav-btn");
        btnDatabase.getStyleClass().add("nav-btn");

        btnComparer.setOnAction(e -> { setActive(btnComparer); onComparer.run(); });
        btnDatabase.setOnAction(e -> { setActive(btnDatabase); onDatabase.run(); });

        HBox centerBtns = new HBox(8, btnComparer, btnDatabase);
        centerBtns.setAlignment(Pos.CENTER);

        // ── Badge statut (vert clair) ────────────────────────────────
        Label dot = new Label("●");
        dot.getStyleClass().add("status-dot");

        countTxt = new Label("0 personnes identifiées");
        countTxt.getStyleClass().add("status-text");

        HBox statusBadge = new HBox(5, dot, countTxt);
        statusBadge.setAlignment(Pos.CENTER);
        statusBadge.getStyleClass().add("status-badge");

        // ── Spacers ──────────────────────────────────────────────────
        Region spacerL = new Region();
        Region spacerR = new Region();
        HBox.setHgrow(spacerL, Priority.ALWAYS);
        HBox.setHgrow(spacerR, Priority.ALWAYS);

        root = new HBox(brand, spacerL, centerBtns, spacerR, statusBadge);
        root.setAlignment(Pos.CENTER_LEFT);
        root.setPadding(new Insets(0, 30, 0, 30));
        root.setPrefHeight(56);
        root.getStyleClass().add("nav-bar");

        setActive(btnComparer);
    }

    /** Met à jour le badge avec le nombre réel de personnes dans le dataset. */
    public void updatePersonCount(int count) {
        countTxt.setText(count + " personne" + (count > 1 ? "s" : "") + " identifiée" + (count > 1 ? "s" : ""));
    }

    public void setActiveComparer() { setActive(btnComparer); }
    public void setActiveDatabase() { setActive(btnDatabase); }

    private void setActive(Button active) {
        btnComparer.getStyleClass().removeAll("nav-active");
        btnDatabase.getStyleClass().removeAll("nav-active");
        active.getStyleClass().add("nav-active");
    }

    public Node getRoot() { return root; }
}