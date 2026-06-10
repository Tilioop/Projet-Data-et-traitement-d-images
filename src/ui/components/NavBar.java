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

/**
 * Navigation bar displayed at the top of the main window.
 * Contains the CY Tech logo, navigation buttons between views,
 * and a badge showing the number of persons in the database.
 */
public class NavBar {

    // ── Fields ─────────────────────────────────────────────────────

    private final HBox root;
    private Button btnComparer;
    private Button btnDatabase;
    private Label  countTxt;

    // ── Constructor ────────────────────────────────────────────────

    /**
     * Creates the navigation bar with its two view buttons.
     *
     * @param onComparer action triggered when the "Compare" button is clicked
     * @param onDatabase action triggered when the "Database" button is clicked
     */
    public NavBar(Runnable onComparer, Runnable onDatabase) {
        HBox brand       = buildBrand();
        HBox centerBtns  = buildCenterButtons(onComparer, onDatabase);
        HBox statusBadge = buildStatusBadge();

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

    // ── Public API ─────────────────────────────────────────────────

    /**
     * Updates the status badge with the number of persons in the database.
     *
     * @param count number of persons in the dataset
     */
    public void updatePersonCount(int count) {
        String suffix = count > 1 ? "s" : "";
        countTxt.setText(count + " personne" + suffix + " identifiée" + suffix);
    }

    /** Visually activates the "Compare" button. */
    public void setActiveComparer() { setActive(btnComparer); }

    /** Visually activates the "Database" button. */
    public void setActiveDatabase() { setActive(btnDatabase); }

    /** Returns the root JavaFX node of the navigation bar. */
    public Node getRoot() { return root; }

    // ── Private helpers ────────────────────────────────────────────

    private HBox buildBrand() {
        Circle outerCircle = new Circle(12);
        outerCircle.getStyleClass().add("logo-outer");

        Circle innerCircle = new Circle(12);
        innerCircle.getStyleClass().add("logo-inner");
        innerCircle.setTranslateX(-8);
        innerCircle.setTranslateY(-8);

        StackPane logo = new StackPane(outerCircle, innerCircle);
        logo.setPrefSize(28, 28);
        logo.setMaxSize(28, 28);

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
        return brand;
    }

    private HBox buildCenterButtons(Runnable onComparer, Runnable onDatabase) {
        btnComparer = new Button("⇅  Comparer");
        btnDatabase = new Button("☰  Base de données");

        btnComparer.getStyleClass().add("nav-btn");
        btnDatabase.getStyleClass().add("nav-btn");

        btnComparer.setOnAction(e -> { setActive(btnComparer); onComparer.run(); });
        btnDatabase.setOnAction(e -> { setActive(btnDatabase); onDatabase.run(); });

        HBox box = new HBox(8, btnComparer, btnDatabase);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    private HBox buildStatusBadge() {
        Label dot = new Label("●");
        dot.getStyleClass().add("status-dot");

        countTxt = new Label("0 personnes identifiées");
        countTxt.getStyleClass().add("status-text");

        HBox badge = new HBox(5, dot, countTxt);
        badge.setAlignment(Pos.CENTER);
        badge.getStyleClass().add("status-badge");
        return badge;
    }

    private void setActive(Button active) {
        btnComparer.getStyleClass().removeAll("nav-active");
        btnDatabase.getStyleClass().removeAll("nav-active");
        active.getStyleClass().add("nav-active");
    }
}
