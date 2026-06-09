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

    // ── Constants ──────────────────────────────────────────────────

    private static final int    LOGO_RADIUS        = 12;
    private static final int    LOGO_INNER_OFFSET  = -8;
    private static final int    LOGO_SIZE          = 28;
    private static final int    NAV_HEIGHT         = 56;
    private static final int    NAV_PADDING_H      = 30;
    private static final int    STATUS_SPACING     = 5;
    private static final int    CENTER_SPACING     = 8;
    private static final int    BRAND_SPACING      = 8;

    // ── Fields ─────────────────────────────────────────────────────

    private final HBox root;
    private Button btnComparer;
    private Button btnDatabase;
    private Label  countTxt;

    // ── Constructor ────────────────────────────────────────────────

    public NavBar(Runnable onComparer, Runnable onDatabase) {
        HBox brand      = buildBrand();
        HBox centerBtns = buildCenterButtons(onComparer, onDatabase);
        HBox statusBadge = buildStatusBadge();

        Region spacerL = new Region();
        Region spacerR = new Region();
        HBox.setHgrow(spacerL, Priority.ALWAYS);
        HBox.setHgrow(spacerR, Priority.ALWAYS);

        root = new HBox(brand, spacerL, centerBtns, spacerR, statusBadge);
        root.setAlignment(Pos.CENTER_LEFT);
        root.setPadding(new Insets(0, NAV_PADDING_H, 0, NAV_PADDING_H));
        root.setPrefHeight(NAV_HEIGHT);
        root.getStyleClass().add("nav-bar");

        setActive(btnComparer);
    }

    // ── Public API ─────────────────────────────────────────────────

    /**
     * Updates the status badge with the actual number of people in the dataset.
     *
     * @param count number of identified people
     */
    public void updatePersonCount(int count) {
        String suffix = count > 1 ? "s" : "";
        countTxt.setText(count + " personne" + suffix + " identifiée" + suffix);
    }

    public void setActiveComparer() { setActive(btnComparer); }
    public void setActiveDatabase() { setActive(btnDatabase); }

    public Node getRoot() { return root; }

    // ── Private helpers ────────────────────────────────────────────

    private HBox buildBrand() {
        Circle outerCircle = new Circle(LOGO_RADIUS);
        outerCircle.getStyleClass().add("logo-outer");

        Circle innerCircle = new Circle(LOGO_RADIUS);
        innerCircle.getStyleClass().add("logo-inner");
        innerCircle.setTranslateX(LOGO_INNER_OFFSET);
        innerCircle.setTranslateY(LOGO_INNER_OFFSET);

        StackPane logo = new StackPane(outerCircle, innerCircle);
        logo.setPrefSize(LOGO_SIZE, LOGO_SIZE);
        logo.setMaxSize(LOGO_SIZE, LOGO_SIZE);

        Label brandTitle = new Label("Reconnaissance Faciale ");
        brandTitle.getStyleClass().add("nav-brand-title");

        Label pcaSuffix = new Label("- PCA");
        pcaSuffix.getStyleClass().add("nav-brand-pca");

        HBox titleRow = new HBox(0, brandTitle, pcaSuffix);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label brandSub = new Label("CY Cergy Paris Université");
        brandSub.getStyleClass().add("nav-brand-sub");

        VBox brandText = new VBox(1, titleRow, brandSub);

        HBox brand = new HBox(BRAND_SPACING, logo, brandText);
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

        HBox box = new HBox(CENTER_SPACING, btnComparer, btnDatabase);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    private HBox buildStatusBadge() {
        Label dot = new Label("●");
        dot.getStyleClass().add("status-dot");

        countTxt = new Label("0 personnes identifiées");
        countTxt.getStyleClass().add("status-text");

        HBox badge = new HBox(STATUS_SPACING, dot, countTxt);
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