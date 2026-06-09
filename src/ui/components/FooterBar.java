package ui.components;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

public class FooterBar {

    // ── Constants ──────────────────────────────────────────────────

    private static final String STYLE_HEADING = "-fx-font-size: 13px; -fx-text-fill: #CBD5E0; -fx-font-weight: 600;";
    private static final String STYLE_BODY    = "-fx-font-size: 11px; -fx-text-fill: #718096;";
    private static final String STYLE_TECH    = "-fx-font-size: 10px; -fx-text-fill: #4A5568;";

    // ── Fields ─────────────────────────────────────────────────────

    private final BorderPane root;

    // ── Constructor ────────────────────────────────────────────────

    public FooterBar() {
        VBox leftBox  = buildLeftBox();
        VBox rightBox = buildRightBox();

        root = new BorderPane();
        root.setLeft(leftBox);
        root.setRight(rightBox);
        root.setPadding(new Insets(16, 28, 16, 28));
        root.getStyleClass().add("footer-bar");

        BorderPane.setAlignment(leftBox,  Pos.CENTER_LEFT);
        BorderPane.setAlignment(rightBox, Pos.CENTER_RIGHT);
    }

    // ── Public API ─────────────────────────────────────────────────

    public Node getRoot() { return root; }

    // ── Private helpers ────────────────────────────────────────────

    private static VBox buildLeftBox() {
        Label title = new Label("CY Tech  \u2013  Projet ING1  \u2013  2025-2026");
        title.setStyle(STYLE_HEADING);

        Label description = new Label("Reconnaissance Faciale par Analyse en Composantes Principales (PCA)");
        description.setStyle(STYLE_BODY);

        Label tech = new Label("JavaFX  \u00b7  Java 17  \u00b7  Eigenfaces / PCA");
        tech.setStyle(STYLE_TECH);

        VBox box = new VBox(4, title, description, tech);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private static VBox buildRightBox() {
        Label heading = new Label("\u00c9quipe de d\u00e9veloppement");
        heading.setStyle(STYLE_HEADING);

        Label member1 = new Label("BAZOGE-COVILLE F.  \u00b7  DULHOSTE E.  \u00b7  FIKRI Y.");
        member1.setStyle(STYLE_BODY);

        Label member2 = new Label("MACHERET E.  \u00b7  PRETO T.");
        member2.setStyle(STYLE_BODY);

        VBox box = new VBox(4, heading, member1, member2);
        box.setAlignment(Pos.CENTER_RIGHT);
        return box;
    }
}