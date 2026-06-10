package ui.components;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

/**
 * Static footer displayed at the bottom of the main window.
 * Shows the project name, technical stack, and team members.
 */
public class FooterBar {

    // ── Fields ─────────────────────────────────────────────────────

    private final BorderPane root;

    // ── Constructor ────────────────────────────────────────────────

    /** Builds the footer with its two columns (project on the left, team on the right). */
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

    /** Returns the root JavaFX node of the footer. */
    public Node getRoot() { return root; }

    // ── Private helpers ────────────────────────────────────────────

    private static VBox buildLeftBox() {
        Label title = new Label("CY Tech  –  Projet ING1  –  2025-2026");
        title.getStyleClass().add("footer-label-heading");

        Label description = new Label("Reconnaissance Faciale par Analyse en Composantes Principales (PCA)");
        description.getStyleClass().add("footer-label-body");

        Label tech = new Label("JavaFX  ·  Java 21  ·  Eigenfaces / PCA");
        tech.getStyleClass().add("footer-label-tech");

        VBox box = new VBox(4, title, description, tech);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private static VBox buildRightBox() {
        Label heading = new Label("Équipe de développement");
        heading.getStyleClass().add("footer-label-heading");

        Label member1 = new Label("BAZOGE-COVILLE F.  ·  DULHOSTE E.  ·  FIKRI Y.");
        member1.getStyleClass().add("footer-label-body");

        Label member2 = new Label("MACHERET E.  ·  PRETO T.");
        member2.getStyleClass().add("footer-label-body");

        VBox box = new VBox(4, heading, member1, member2);
        box.setAlignment(Pos.CENTER_RIGHT);
        return box;
    }
}
