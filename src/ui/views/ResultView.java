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

/**
 * View displaying the results of a face identification.
 * Shows up to the 3 best matches with their similarity scores,
 * or a failure message if no face is recognised.
 */
public class ResultView {

    // ── Seuils de reconnaissance ───────────────────────────────────

    private static final double SCORE_THRESHOLD_MIN = 0.60;
    private static final double SCORE_THRESHOLD_HI  = 0.85;
    private static final double SCORE_THRESHOLD_LO  = 0.5;
    private static final double SCORE_THRESHOLD_MID = 0.75;
    private static final int    TOP_MATCHES         = 3;

    private static final String[] RANKS = {"1er", "2ème", "3ème"};

    // ── Fields ─────────────────────────────────────────────────────

    private final HBox root;

    // ── Constructors ───────────────────────────────────────────────

    /**
     * Builds the result view with the list of matches and the rejection context.
     *
     * @param queryImage the image file submitted by the user
     * @param matches    the list of matches found (may be {@code null})
     * @param notAFace   {@code true} if the image was rejected as not a face
     */
    public ResultView(File queryImage, List<FaceRecognizer.Match> matches, boolean notAFace) {
        VBox leftPanel  = buildLeftPanel(queryImage);
        VBox rightPanel = buildRightPanel(matches, notAFace);

        root = new HBox(leftPanel, rightPanel);
        root.getStyleClass().add("result-view");
    }

    /** Builds the view with matches, without an explicit rejection context. */
    public ResultView(File queryImage, List<FaceRecognizer.Match> matches) {
        this(queryImage, matches, false);
    }

    /** Builds the view without matches (recognition failed). */
    public ResultView(File queryImage) {
        this(queryImage, null, false);
    }

    // ── Public API ─────────────────────────────────────────────────

    /** Returns the root JavaFX node of this view. */
    public Node getRoot() { return root; }

    // ── Private — builders ─────────────────────────────────────────

    private static VBox buildLeftPanel(File queryImage) {
        ImageView imageView = new ImageView(new Image(queryImage.toURI().toString()));
        imageView.setFitWidth(220);
        imageView.setFitHeight(220);
        imageView.setPreserveRatio(true);
        Rectangle clip = new Rectangle(220, 220);
        clip.setArcWidth(12);
        clip.setArcHeight(12);
        imageView.setClip(clip);

        Label queryLabel = new Label("Image analysée");
        queryLabel.getStyleClass().add("query-label");

        VBox panel = new VBox(10, queryLabel, imageView);
        panel.setAlignment(Pos.TOP_CENTER);
        panel.setPadding(new Insets(20, 30, 20, 20));
        panel.getStyleClass().add("result-left");
        return panel;
    }

    private VBox buildRightPanel(List<FaceRecognizer.Match> matches, boolean notAFace) {
        Label title = new Label("Top 3 correspondances");
        title.getStyleClass().add("result-title");

        VBox panel = new VBox(14, title);
        panel.setPadding(new Insets(20, 20, 20, 10));
        panel.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(panel, Priority.ALWAYS);

        List<FaceRecognizer.Match> displayed = new java.util.ArrayList<>();
        if (matches != null) {
            for (FaceRecognizer.Match m : matches)
                if (m.score >= SCORE_THRESHOLD_MIN) displayed.add(m);
        }

        if (displayed.isEmpty()) {
            String msg = notAFace
                ? "Cette image ne semble pas être un visage."
                : "Aucune correspondance trouvée dans la base.";
            Label noResult = new Label(msg);
            noResult.getStyleClass().add("query-label");
            panel.getChildren().add(noResult);
        } else {
            int limit = Math.min(TOP_MATCHES, displayed.size());
            for (int i = 0; i < limit; i++) {
                FaceRecognizer.Match m = displayed.get(i);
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
        bar.setPrefWidth(260);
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
            iv.setFitWidth(64);
            iv.setFitHeight(64);
            iv.setPreserveRatio(true);
            Rectangle clip = new Rectangle(64, 64);
            clip.setArcWidth(10);
            clip.setArcHeight(10);
            iv.setClip(clip);
            return iv;
        }
        Region r = new Region();
        r.setPrefSize(64, 64);
        r.setMinSize(64, 64);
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
            return new Image(files[0].toURI().toString(), 64, 64, true, true);
        } catch (Exception e) {
            return null;
        }
    }
}