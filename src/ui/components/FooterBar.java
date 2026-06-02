package ui.components;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

public class FooterBar {

    private final BorderPane root;

    public FooterBar() {

        // ── Gauche : infos projet ────────────────────────────────────
        Label leftTop = new Label("CY Tech  \u2013  Projet ING1  \u2013  2025-2026");
        leftTop.setStyle("-fx-font-size: 13px; -fx-text-fill: #CBD5E0; -fx-font-weight: 600;");

        Label leftBot = new Label("Reconnaissance Faciale par Analyse en Composantes Principales (PCA)");
        leftBot.setStyle("-fx-font-size: 11px; -fx-text-fill: #718096;");

        Label techLabel = new Label("JavaFX  \u00b7  Java 17  \u00b7  Eigenfaces / PCA");
        techLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #4A5568;");

        VBox leftBox = new VBox(4, leftTop, leftBot, techLabel);
        leftBox.setAlignment(Pos.CENTER_LEFT);

        // ── Droite : equipe ──────────────────────────────────────────
        Label rightTop = new Label("\u00c9quipe de d\u00e9veloppement");
        rightTop.setStyle("-fx-font-size: 13px; -fx-text-fill: #CBD5E0; -fx-font-weight: 600;");

        Label member1 = new Label("BAZOGE-COVILLE F.  \u00b7  DULHOSTE E.  \u00b7  FIKRI Y.");
        member1.setStyle("-fx-font-size: 11px; -fx-text-fill: #718096;");

        Label member2 = new Label("MACHERET E.  \u00b7  PRETO T.");
        member2.setStyle("-fx-font-size: 11px; -fx-text-fill: #718096;");

        VBox rightBox = new VBox(4, rightTop, member1, member2);
        rightBox.setAlignment(Pos.CENTER_RIGHT);

        root = new BorderPane();
        root.setLeft(leftBox);
        root.setRight(rightBox);
        root.setPadding(new Insets(16, 28, 16, 28));
        root.getStyleClass().add("footer-bar");

        BorderPane.setAlignment(leftBox,  Pos.CENTER_LEFT);
        BorderPane.setAlignment(rightBox, Pos.CENTER_RIGHT);
    }

    public Node getRoot() { return root; }
}