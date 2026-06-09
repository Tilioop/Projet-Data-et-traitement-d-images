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
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Comparator;

public class ResultView {

    // ── Constants ──────────────────────────────────────────────────

    private static final int    QUERY_IMAGE_SIZE   = 220;
    private static final int    QUERY_IMAGE_ARC    = 12;
    private static final int    THUMB_SIZE         = 64;
    private static final int    THUMB_ARC          = 10;
    private static final int    SCORE_BAR_WIDTH    = 260;
    private static final double SCORE_THRESHOLD_HI = 0.85;
    private static final double SCORE_THRESHOLD_LO = 0.5;
    private static final double SCORE_THRESHOLD_MID = 0.75;
    private static final int    TOP_MATCHES        = 3;

    private static final String[] RANKS = {"1er", "2ème", "3ème"};

    // ── Fields ─────────────────────────────────────────────────────

    private final HBox root;

    // ── Constructors ───────────────────────────────────────────────

    public ResultView(File queryImage, List<FaceRecognizer.Match> matches) {
        VBox leftPanel  = buildLeftPanel(queryImage);
        VBox rightPanel = buildRightPanel(matches);

        root = new HBox(leftPanel, rightPanel);
        root.getStyleClass().add("result-view");
    }

    public ResultView(File queryImage) {
        this(queryImage, null);
    }

    // ── Public API ─────────────────────────────────────────────────

    public Node getRoot() { return root; }

    // ── Private — builders ─────────────────────────────────────────

    private static VBox buildLeftPanel(File queryImage) {
        ImageView imageView = new ImageView(new Image(queryImage.toURI().toString()));
        imageView.setFitWidth(QUERY_IMAGE_SIZE);
        imageView.setFitHeight(QUERY_IMAGE_SIZE);
        imageView.setPreserveRatio(true);
        Rectangle clip = new Rectangle(QUERY_IMAGE_SIZE, QUERY_IMAGE_SIZE);
        clip.setArcWidth(QUERY_IMAGE_ARC);
        clip.setArcHeight(QUERY_IMAGE_ARC);
        imageView.setClip(clip);

        Label queryLabel = new Label("Image analysée");
        queryLabel.getStyleClass().add("query-label");

        VBox panel = new VBox(10, queryLabel, imageView);
        panel.setAlignment(Pos.TOP_CENTER);
        panel.setPadding(new Insets(20, 30, 20, 20));
        panel.getStyleClass().add("result-left");
        return panel;
    }

    private VBox buildRightPanel(List<FaceRecognizer.Match> matches) {
        Label title = new Label("Top 3 correspondances");
        title.getStyleClass().add("result-title");

        VBox panel = new VBox(14, title);
        panel.setPadding(new Insets(20, 20, 20, 10));
        panel.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(panel, Priority.ALWAYS);

        if (matches == null || matches.isEmpty()) {
            Label noResult = new Label("Aucune correspondance trouvée dans la base.");
            noResult.getStyleClass().add("query-label");
            panel.getChildren().add(noResult);
        } else {
            int limit = Math.min(TOP_MATCHES, matches.size());
            for (int i = 0; i < limit; i++) {
                FaceRecognizer.Match m = matches.get(i);
                String name = m.person.getFirstName() + " " + m.person.getLastName();
                panel.getChildren().add(buildCard(RANKS[i], name, m.score, findFirstImage(m.person)));
            }
        }
        return panel;
    }

    private static VBox buildCard(String rank, String name, double score, Image personImg) {
        Node thumb = buildThumb(personImg);

        Label nameLabel = new Label(rank + "  —  " + name);
        nameLabel.getStyleClass().add("card-rank");

        HBox header = new HBox(8, nameLabel);
        header.setAlignment(Pos.CENTER_LEFT);
        if (score >= SCORE_THRESHOLD_HI) {
            Label badge = new Label("\u2713 RECONNU");
            badge.setStyle("-fx-background-color: #E6FFFA; -fx-text-fill: #234E52;"
                         + "-fx-font-size: 10px; -fx-font-weight: bold;"
                         + "-fx-background-radius: 4; -fx-padding: 2 6 2 6;");
            header.getChildren().add(badge);
        }

        Label pctLabel = new Label(String.format("%.1f%%", score * 100));
        pctLabel.getStyleClass().add("card-pct");
        if (score < SCORE_THRESHOLD_LO) {
            pctLabel.setStyle("-fx-text-fill: #E53E3E; -fx-font-weight: bold;");
        } else if (score < SCORE_THRESHOLD_MID) {
            pctLabel.setStyle("-fx-text-fill: #DD6B20; -fx-font-weight: bold;");
        }

        ProgressBar bar = new ProgressBar(score);
        bar.setPrefWidth(SCORE_BAR_WIDTH);
        bar.getStyleClass().add("card-bar");

        HBox barRow = new HBox(10, bar, pctLabel);
        barRow.setAlignment(Pos.CENTER_LEFT);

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

    private static Node buildThumb(Image personImg) {
        if (personImg != null && !personImg.isError()) {
            ImageView iv = new ImageView(personImg);
            iv.setFitWidth(THUMB_SIZE);
            iv.setFitHeight(THUMB_SIZE);
            iv.setPreserveRatio(true);
            Rectangle clip = new Rectangle(THUMB_SIZE, THUMB_SIZE);
            clip.setArcWidth(THUMB_ARC);
            clip.setArcHeight(THUMB_ARC);
            iv.setClip(clip);
            return iv;
        }
        Region r = new Region();
        r.setPrefSize(THUMB_SIZE, THUMB_SIZE);
        r.setMinSize(THUMB_SIZE, THUMB_SIZE);
        r.setStyle("-fx-background-color: linear-gradient(to bottom,#718096,#4A5568);"
                 + "-fx-background-radius:10;");
        return r;
    }

    // ── Private — image lookup ─────────────────────────────────────

    private static Image findFirstImage(Person p) {
        File dir = new File(p.getPath());
        if (!dir.exists() || !dir.isDirectory()) return null;

        String fn = p.getFirstName().toLowerCase();
        String ln = p.getLastName().toLowerCase();

        File[] files = dir.listFiles(f -> {
            String n = f.getName().toLowerCase();
            return (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png"))
                && n.startsWith(fn + "_" + ln);
        });

        if (files == null || files.length == 0) {
            files = dir.listFiles(f -> {
                String n = f.getName().toLowerCase();
                return n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png");
            });
        }

        if (files == null || files.length == 0) return null;
        Arrays.sort(files, Comparator.comparing(File::getName));
        try {
            return new Image(files[0].toURI().toString(), THUMB_SIZE, THUMB_SIZE, true, true);
        } catch (Exception e) {
            return null;
        }
    }
}