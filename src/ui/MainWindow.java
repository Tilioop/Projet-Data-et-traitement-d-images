package ui;

import app.DataSet;
import app.FaceRecognizer;
import app.Image;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import ui.components.FooterBar;
import ui.components.NavBar;
import ui.views.DatabaseView;
import ui.views.HomeView;
import ui.views.ResultView;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.function.Consumer;

public class MainWindow {

    // ── Constants ──────────────────────────────────────────────────

    private static final String DATASET_PATH     = "DataSets/original";
    private static final double SENSITIVITY       = 2.0;
    private static final double VARIANCE_RATIO    = 0.95;
    private static final int    WINDOW_WIDTH      = 900;
    private static final int    WINDOW_HEIGHT     = 600;
    private static final int    WINDOW_MIN_WIDTH  = 1000;
    private static final int    WINDOW_MIN_HEIGHT = 800;
    private static final int    SPINNER_SIZE      = 48;
    private static final int    LOADING_SPACING   = 16;

    // ── Fields ─────────────────────────────────────────────────────

    private final Stage      stage;
    private final BorderPane root;
    private final NavBar     navBar;

    private DataSet        dataset;
    private FaceRecognizer recognizer;
    private boolean        modelReady   = false;
    private DatabaseView   databaseView = null;

    // ── Constructor ────────────────────────────────────────────────

    public MainWindow(Stage stage) {
        this.stage = stage;
        this.root  = new BorderPane();

        navBar = new NavBar(this::showHomeView, this::showDatabaseView);
        root.setTop(navBar.getRoot());
        root.setBottom(new FooterBar().getRoot());

        Scene scene = new Scene(root, WINDOW_WIDTH, WINDOW_HEIGHT);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        stage.setTitle("Reconnaissance Faciale – PCA");
        stage.setScene(scene);

        showHomeView();
        loadModelAsync();
    }

    // ── Public API ─────────────────────────────────────────────────

    public void show() {
        stage.setMinWidth(WINDOW_MIN_WIDTH);
        stage.setMinHeight(WINDOW_MIN_HEIGHT);
        stage.show();
    }

    // ── Navigation ─────────────────────────────────────────────────

    private void showHomeView() {
        if (databaseView != null) databaseView.autoSaveIfPending();
        navBar.setActiveComparer();
        root.setCenter(new HomeView(stage, this::onImageSelected).getRoot());
    }

    private void showDatabaseView() {
        navBar.setActiveDatabase();
        if (dataset == null || recognizer == null) {
            showLoadingView("Modèle en cours de chargement…");
            return;
        }
        databaseView = new DatabaseView(dataset, stage, this::retrainModelAsync);
        root.setCenter(databaseView.getRoot());
    }

    private void showLoadingView(String message) {
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(SPINNER_SIZE, SPINNER_SIZE);

        Label lbl = new Label(message);
        lbl.setStyle("-fx-font-size: 14px; -fx-text-fill: #718096;");

        VBox box = new VBox(LOADING_SPACING, spinner, lbl);
        box.setAlignment(Pos.CENTER);

        StackPane pane = new StackPane(box);
        pane.setStyle("-fx-background-color: #F8F9FA;");
        root.setCenter(pane);
    }

    // ── Image recognition ──────────────────────────────────────────

    private void onImageSelected(File file) {
        navBar.setActiveComparer();

        if (!modelReady) {
            showLoadingView("Modèle en cours de chargement…");
            return;
        }

        showLoadingView("Analyse en cours…");

        Task<FaceRecognizer.RobustResult> task = new Task<>() {
            @Override
            protected FaceRecognizer.RobustResult call() throws Exception {
                BufferedImage bImg = ImageIO.read(file);
                int w = bImg.getWidth(), h = bImg.getHeight();
                double[][] pixels = new double[h][w];
                for (int row = 0; row < h; row++)
                    for (int col = 0; col < w; col++)
                        pixels[row][col] = bImg.getRGB(col, row);
                return recognizer.evaluate(new Image(0, w, h, pixels));
            }
        };

        task.setOnSucceeded(e -> {
            FaceRecognizer.RobustResult result  = task.getValue();
            List<FaceRecognizer.Match>  matches = result.recognized ? result.matches : null;
            Platform.runLater(() -> root.setCenter(new ResultView(file, matches).getRoot()));
        });

        task.setOnFailed(e -> {
            task.getException().printStackTrace();
            Platform.runLater(() -> root.setCenter(new ResultView(file, null).getRoot()));
        });

        startDaemonThread(task, "Recognizer");
    }

    // ── Model loading / retraining ─────────────────────────────────

    private void loadModelAsync() {
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                dataset    = new DataSet(DATASET_PATH);
                recognizer = new FaceRecognizer(dataset, SENSITIVITY, VARIANCE_RATIO);
                recognizer.train();
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            modelReady = true;
            Platform.runLater(() -> navBar.updatePersonCount(dataset.getPeople().size()));
            System.out.println("Modèle prêt. " + dataset);
            showHomeView();
        });

        task.setOnFailed(e -> {
            System.err.println("Échec du chargement du modèle : " + task.getException().getMessage());
            task.getException().printStackTrace();
            modelReady = false;
        });

        startDaemonThread(task, "ModelLoader");
    }

    /**
     * Lance un retrain en arrière-plan.
     * Appelle {@code onDone} sur le FX thread une fois terminé (succès ou échec).
     *
     * @param onDone callback appelé quand le retrain est fini
     */
    private void retrainModelAsync(Runnable onDone) {
        if (dataset == null || recognizer == null) {
            System.err.println("Impossible de recalculer : modèle non initialisé.");
            if (onDone != null) Platform.runLater(onDone);
            return;
        }

        modelReady = false;

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                recognizer.train();
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            modelReady = true;
            Platform.runLater(() -> {
                navBar.updatePersonCount(dataset.getPeople().size());
                System.out.println("Modèle mis à jour. " + dataset);
                if (onDone != null) onDone.run();
            });
        });

        task.setOnFailed(e -> {
            System.err.println("Échec du retrain : " + task.getException().getMessage());
            task.getException().printStackTrace();
            modelReady = false;
            Platform.runLater(() -> { if (onDone != null) onDone.run(); });
        });

        startDaemonThread(task, "ModelRetrain");
    }

    // ── Private helper ─────────────────────────────────────────────

    private static void startDaemonThread(Task<?> task, String name) {
        Thread t = new Thread(task, name);
        t.setDaemon(true);
        t.start();
    }
}