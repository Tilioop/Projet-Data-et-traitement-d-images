package ui.views;

import app.FaceRecognizer;
import app.Person;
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
import javafx.scene.shape.Rectangle;

import java.io.File;
import java.util.Arrays;
import java.util.List;

public class ResultView {

    private final HBox root;

    public ResultView(File queryImage, List<FaceRecognizer.Match> matches) {

        // ── Panneau gauche : image analysée ──────────────────────────
        ImageView imageView = new ImageView(
                new Image(queryImage.toURI().toString()));
        imageView.setFitWidth(220);
        imageView.setFitHeight(220);
        imageView.setPreserveRatio(true);
        Rectangle clip = new Rectangle(220, 220);
        clip.setArcWidth(12); clip.setArcHeight(12);
        imageView.setClip(clip);

        Label queryLabel = new Label("Image analysée");
        queryLabel.getStyleClass().add("query-label");

        VBox leftPanel = new VBox(10, queryLabel, imageView);
        leftPanel.setAlignment(Pos.TOP_CENTER);
        leftPanel.setPadding(new Insets(20, 30, 20, 20));
        leftPanel.getStyleClass().add("result-left");

        // ── Panneau droit : Top-3 ────────────────────────────────────
        VBox rightPanel = new VBox(14);
        rightPanel.setPadding(new Insets(20, 20, 20, 10));
        rightPanel.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(rightPanel, Priority.ALWAYS);

        Label title = new Label("Top 3 correspondances");
        title.getStyleClass().add("result-title");
        rightPanel.getChildren().add(title);

        if (matches == null || matches.isEmpty()) {
            Label noResult = new Label("Aucune correspondance trouvée dans la base.");
            noResult.getStyleClass().add("query-label");
            rightPanel.getChildren().add(noResult);
        } else {
            String[] ranks = {"1er", "2ème", "3ème"};
            int limit = Math.min(3, matches.size());
            for (int i = 0; i < limit; i++) {
                FaceRecognizer.Match m = matches.get(i);
                String name = m.person.getFirstName() + " " + m.person.getLastName();
                Image personImg = findFirstImage(m.person);
                rightPanel.getChildren().add(buildCard(ranks[i], name, m.score, personImg));
            }
        }

        root = new HBox(leftPanel, rightPanel);
        root.getStyleClass().add("result-view");
    }

    public ResultView(File queryImage) {
        this(queryImage, null);
    }

    // ── Cherche la première image de la personne ──────────────────

    private Image findFirstImage(Person p) {
        File dir = new File(p.getPath());
        if (!dir.exists() || !dir.isDirectory()) return null;

        String firstName = p.getFirstName().toLowerCase();
        String lastName  = p.getLastName().toLowerCase();

        File[] files = dir.listFiles(f -> {
            String n = f.getName().toLowerCase();
            return (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png"))
                && n.startsWith(firstName + "_" + lastName);
        });

        if (files == null || files.length == 0) {
            files = dir.listFiles(f -> {
                String n = f.getName().toLowerCase();
                return n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png");
            });
        }

        if (files == null || files.length == 0) return null;
        Arrays.sort(files, (a, b) -> a.getName().compareTo(b.getName()));
        try {
            return new Image(files[0].toURI().toString(), 64, 64, true, true);
        } catch (Exception e) {
            return null;
        }
    }

    // ── Carte résultat avec miniature ─────────────────────────────

    private VBox buildCard(String rank, String name, double score, Image personImg) {

        // Miniature de la personne
        Node thumb;
        if (personImg != null && !personImg.isError()) {
            ImageView iv = new ImageView(personImg);
            iv.setFitWidth(64);
            iv.setFitHeight(64);
            iv.setPreserveRatio(true);
            Rectangle c = new Rectangle(64, 64);
            c.setArcWidth(10); c.setArcHeight(10);
            iv.setClip(c);
            thumb = iv;
        } else {
            javafx.scene.layout.Region r = new javafx.scene.layout.Region();
            r.setPrefSize(64, 64);
            r.setMinSize(64, 64);
            r.setStyle("-fx-background-color: linear-gradient(to bottom,#718096,#4A5568);"
                     + "-fx-background-radius:10;");
            thumb = r;
        }

        // Rang + nom
        Label nameLabel = new Label(rank + "  —  " + name);
        nameLabel.getStyleClass().add("card-rank");

        // Badge RECONNU
        HBox header = new HBox(8, nameLabel);
        header.setAlignment(Pos.CENTER_LEFT);
        if (score >= 0.85) {
            Label badge = new Label("\u2713 RECONNU");
            badge.setStyle("-fx-background-color: #E6FFFA; -fx-text-fill: #234E52;"
                         + "-fx-font-size: 10px; -fx-font-weight: bold;"
                         + "-fx-background-radius: 4; -fx-padding: 2 6 2 6;");
            header.getChildren().add(badge);
        }

        // Barre de score
        String pctText = String.format("%.1f%%", score * 100);
        Label pctLabel = new Label(pctText);
        pctLabel.getStyleClass().add("card-pct");
        if (score < 0.5) {
            pctLabel.setStyle("-fx-text-fill: #E53E3E; -fx-font-weight: bold;");
        } else if (score < 0.75) {
            pctLabel.setStyle("-fx-text-fill: #DD6B20; -fx-font-weight: bold;");
        }

        ProgressBar bar = new ProgressBar(score);
        bar.setPrefWidth(260);
        bar.getStyleClass().add("card-bar");

        HBox barRow = new HBox(10, bar, pctLabel);
        barRow.setAlignment(Pos.CENTER_LEFT);

        // Infos texte (rang + barre) empilées à droite de la miniature
        VBox info = new VBox(8, header, barRow);
        info.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(info, Priority.ALWAYS);

        HBox content = new HBox(14, thumb, info);
        content.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(content);
        card.setPadding(new Insets(12, 16, 12, 16));
        card.getStyleClass().add("result-card");
        return card;
    }

    public Node getRoot() { return root; }
}