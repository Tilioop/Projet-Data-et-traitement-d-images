package ui.components;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;

public class FooterBar {

    private final BorderPane root;

    public FooterBar() {
        Label left = new Label("CY Tech  –  Projet ING1  –  Reconnaissance faciale par ACP");
        left.getStyleClass().add("footer-label");

        Label right = new Label("2026  |  BAZOGE-COVILLE Franck   DULHOSTE Esteban   FIKRI Younes   MACHERET Emma   PRETO Tilio");
        right.getStyleClass().add("footer-label");

        root = new BorderPane();
        root.setLeft(left);
        root.setRight(right);
        root.setPadding(new Insets(6, 16, 6, 16));
        root.getStyleClass().add("footer-bar");

        BorderPane.setAlignment(left, Pos.CENTER_LEFT);
        BorderPane.setAlignment(right, Pos.CENTER_RIGHT);
    }

    public Node getRoot() { return root; }
}
