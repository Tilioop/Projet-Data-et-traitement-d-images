package ui.views;

import java.io.File;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class ResultView {

    private final HBox root;

    public ResultView(File queryImage) {
        // --- Left: query image ---
        ImageView imageView = new ImageView(new Image(queryImage.toURI().toString()));
        imageView.setFitWidth(240);
        imageView.setFitHeight(240);
        imageView.setPreserveRatio(true);

        Label queryLabel = new Label("Image analysée");
        queryLabel.getStyleClass().add("query-label");

        VBox leftPanel = new VBox(10, queryLabel, imageView);
        leftPanel.setAlignment(Pos.TOP_CENTER);
        leftPanel.setPadding(new Insets(20, 30, 20, 20));
        leftPanel.getStyleClass().add("result-left");

        // --- Right: top 3 (placeholder) ---
        VBox rightPanel = new VBox(14);
        rightPanel.setPadding(new Insets(20, 20, 20, 10));
        rightPanel.setAlignment(Pos.TOP_LEFT);
        rightPanel.getStyleClass().add("result-right");
        HBox.setHgrow(rightPanel, Priority.ALWAYS);

        Label title = new Label("Top 3 correspondances");
        title.getStyleClass().add("result-title");
        rightPanel.getChildren().add(title);

        // TODO: remplacer par les vrais résultats du FaceRecognizer
        rightPanel.getChildren().add(buildCard("1er",  "Jean Dupont",   0.914));
        rightPanel.getChildren().add(buildCard("2eme", "Marie Martin",  0.782));
        rightPanel.getChildren().add(buildCard("3eme", "Paul Bernard",  0.637));

        root = new HBox(leftPanel, rightPanel);
        root.getStyleClass().add("result-view");
    }

    private VBox buildCard(String rank, String name, double score) {
        Label nameLabel = new Label(rank + "  —  " + name);
        nameLabel.getStyleClass().add("card-rank");

        ProgressBar bar = new ProgressBar(score);
        bar.setPrefWidth(300);
        bar.getStyleClass().add("card-bar");

        Label pctLabel = new Label(String.format("%.1f%%", score * 100));
        pctLabel.getStyleClass().add("card-pct");

        HBox barRow = new HBox(10, bar, pctLabel);
        barRow.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(6, nameLabel, barRow);
        card.setPadding(new Insets(12, 16, 12, 16));
        card.getStyleClass().add("result-card");
        return card;
    }

    public Node getRoot() { return root; }
}
