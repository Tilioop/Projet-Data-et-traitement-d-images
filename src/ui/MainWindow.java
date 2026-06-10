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
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.List;

/**
 * Root JavaFX window of the application.
 * Manages navigation between views (home, database, result)
 * and the PCA model lifecycle (asynchronous loading, retraining).
 */
public class MainWindow {

    // ── Configuration ──────────────────────────────────────────────

    private static final String DATASET_PATH  = "DataSets/Original";
    private static final String TESTS_PATH    = "DataSets/Tests";
    private static final double SENSITIVITY   = 1.5;
    private static final double VARIANCE_RATIO = 0.95;

    // ── Fields ─────────────────────────────────────────────────────

    private final Stage      stage;
    private final BorderPane root;
    private final NavBar     navBar;

    private DataSet        dataset;
    private FaceRecognizer recognizer;
    private boolean        modelReady   = false;
    private DatabaseView   databaseView = null;

    // ── Constructor ────────────────────────────────────────────────

    /**
     * Builds the main window: applies CSS, sets up the navigation bar and footer,
     * then starts asynchronous loading of the PCA model.
     *
     * @param stage the JavaFX stage to configure
     */
    public MainWindow(Stage stage) {
        this.stage = stage;
        this.root  = new BorderPane();

        navBar = new NavBar(this::showHomeView, this::showDatabaseView);
        root.setTop(navBar.getRoot());
        root.setBottom(new FooterBar().getRoot());

        Scene scene = new Scene(root, 900, 600);      
        scene.getStylesheets().add(getClass().getResource("/resources/style.css").toExternalForm());
        stage.setTitle("Reconnaissance Faciale – PCA");
        stage.setScene(scene);

        showHomeView();
        loadModelAsync();
    }

    // ── Public API ─────────────────────────────────────────────────

    /** Displays the window with its minimum dimensions and makes it visible. */
    public void show() {
        stage.setMinWidth(1000);
        stage.setMinHeight(800);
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
        spinner.setPrefSize(48, 48);

        Label lbl = new Label(message);
        lbl.setStyle("-fx-font-size: 14px; -fx-text-fill: #718096;");

        VBox box = new VBox(16, spinner, lbl);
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
                return recognizer.evaluate(loadImageAsGray64(file));
            }
        };

        task.setOnSucceeded(e -> {
            FaceRecognizer.RobustResult result   = task.getValue();
            boolean                     notAFace = !result.inDistribution;
            List<FaceRecognizer.Match>  matches  = result.recognized ? result.matches : null;
            Platform.runLater(() -> root.setCenter(new ResultView(file, matches, notAFace).getRoot()));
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
                recognizer.train(null); // thresholds calibrated on training data
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            modelReady = true;
            Platform.runLater(() -> {
                navBar.updatePersonCount(dataset.getPeople().size());
                showHomeView();
            });
            System.out.println("Modèle prêt. " + dataset);
            
            // remove the comment brackets from the comment below to run the automated test on the whole ImageTest file
            /*
            startDaemonThread(new Task<Void>() {
                protected Void call() { runAutomatedTests(); return null; }
            }, "TestRunner");
            */
            
            
        });

        task.setOnFailed(e -> {
            System.err.println("Échec du chargement du modèle : " + task.getException().getMessage());
            task.getException().printStackTrace();
            modelReady = false;
        });

        startDaemonThread(task, "ModelLoader");
    }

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
                // On retrain, no separate val set — fall back to training data
                // (acceptable since retrain is triggered by DB edits, not initial setup)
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

    
    
    
    
    
    
    // ── Automated tests ────────────────────────────────────────────
    // remove the comment prackets from the section below to run an automated test on the whole imageTest file
/*
    // Sweep parameters (skip values already covered by the baseline run)
    private static final double[] SWEEP_VARIANCES = { 0.80, 0.85, 0.90, 0.98 };
    private static final int[]    SWEEP_RESIZES   = { 32, 48, 96 };

    private void runAutomatedTests() {
        File testsDir = new File(TESTS_PATH);
        if (!testsDir.exists()) {
            System.out.println("[TESTS] Dossier introuvable : " + TESTS_PATH);
            return;
        }
        String csvPath = "test_results.csv";
        try (PrintWriter csv = new PrintWriter(new FileWriter(csvPath))) {
            csv.println("variance_ratio,resize_target,dossier,fichier,attendu,résultat,correct,personne,score_pct,t2,recon_error,dmin,raison");

            // ── Baseline : modèle courant ──────────────────────────
            int[] totals = runTestSet(recognizer, VARIANCE_RATIO, 64, testsDir, csv);
            System.out.printf("Baseline (variance=%.2f, resize=64) : %d/%d (%.0f%%)%n",
                              VARIANCE_RATIO, totals[0], totals[1], pct(totals));

            // ── Sweep variance (resize=64 fixe) ───────────────────
            for (double vr : SWEEP_VARIANCES) {
                int[] r = runParametricTest(vr, 64, testsDir, csv);
                System.out.printf("Variance=%.2f  resize=64  → %d/%d (%.0f%%)%n",
                                  vr, r[0], r[1], pct(r));
            }

            // ── Sweep resize (variance courante fixe) ─────────────
            for (int rt : SWEEP_RESIZES) {
                int[] r = runParametricTest(VARIANCE_RATIO, rt, testsDir, csv);
                System.out.printf("Variance=%.2f  resize=%-3d → %d/%d (%.0f%%)%n",
                                  VARIANCE_RATIO, rt, r[0], r[1], pct(r));
            }

            System.out.println("[CSV] " + new File(csvPath).getAbsolutePath());
        } catch (java.io.IOException e) {
            System.err.println("[CSV] Impossible d'écrire : " + e.getMessage());
        }
    }

    private int[] runParametricTest(double varianceRatio, int resizeTarget,
                                    File testsDir, PrintWriter csv) {
        try {
            DataSet ds = new DataSet(DATASET_PATH);
            FaceRecognizer rec = new FaceRecognizer(ds, SENSITIVITY, varianceRatio, resizeTarget);
            rec.train(null);
            return runTestSet(rec, varianceRatio, resizeTarget, testsDir, csv);
        } catch (Exception ex) {
            System.err.printf("[SWEEP] Erreur variance=%.2f resize=%d : %s%n",
                              varianceRatio, resizeTarget, ex.getMessage());
            return new int[]{0, 0};
        }
    }

    private int[] runTestSet(FaceRecognizer rec, double varianceRatio, int resizeTarget,
                              File testsDir, PrintWriter csv) {
        int[] totals = {0, 0};
        totals = addTo(totals, testFolder(new File(testsDir, "Existant"),           true,  rec, varianceRatio, resizeTarget, csv));
        totals = addTo(totals, testFolder(new File(testsDir, "nonExistant"),         true,  rec, varianceRatio, resizeTarget, csv));
        totals = addTo(totals, testFolder(new File(testsDir, "ImageAnimal"),         false, rec, varianceRatio, resizeTarget, csv));
        totals = addTo(totals, testFolder(new File(testsDir, "ImagePasDansDataset"), false, rec, varianceRatio, resizeTarget, csv));
        return totals;
    }

    private int[] testFolder(File folder, boolean expectRecognized,
                              FaceRecognizer rec, double varianceRatio, int resizeTarget,
                              PrintWriter csv) {
        if (!folder.exists()) return new int[]{0, 0};
        File[] files = folder.listFiles(f -> f.isFile() && isImageFile(f));
        if (files == null || files.length == 0) return new int[]{0, 0};
        java.util.Arrays.sort(files);

        int correct = 0;
        for (File f : files) {
            try {
                FaceRecognizer.RobustResult r = rec.evaluate(loadImageAsGray64(f));
                boolean ok = (r.recognized == expectRecognized);
                if (ok) correct++;

                String attendu  = expectRecognized ? "reconnu" : "rejeté";
                String resultat = r.recognized ? "reconnu" : "rejeté";
                String personne = "";
                String scorePct = "";
                String raison   = "";
                String dminStr  = r.dmin == Double.MAX_VALUE ? "MAX" : String.format("%.2f", r.dmin);

                if (r.recognized && !r.matches.isEmpty()) {
                    FaceRecognizer.Match top = r.matches.get(0);
                    personne = top.person.getFirstName() + " " + top.person.getLastName();
                    scorePct = String.format("%.1f", top.score * 100);
                } else {
                    raison = !r.inDistribution ? "non-visage (E>Θr)" : "inconnu (d>Θd)";
                }

                csv.printf("%.2f,%d,%s,%s,%s,%s,%s,%s,%s,%.3f,%.2f,%s,%s%n",
                           varianceRatio, resizeTarget,
                           folder.getName(), f.getName(), attendu, resultat, ok,
                           personne, scorePct, r.t2, r.reconError, dminStr, raison);

            } catch (Exception ex) {
                csv.printf("%.2f,%d,%s,%s,,,,,,,,,ERREUR: %s%n",
                           varianceRatio, resizeTarget, folder.getName(), f.getName(),
                           ex.getMessage());
            }
        }
        return new int[]{correct, files.length};
    }

    private static double pct(int[] r) { return r[1] > 0 ? 100.0 * r[0] / r[1] : 0; }

    private static int[] addTo(int[] a, int[] b) {
        return new int[]{a[0] + b[0], a[1] + b[1]};
    }

    private static boolean isImageFile(File f) {
        String n = f.getName().toLowerCase();
        return n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png");
    }
*/
    
    
    
    
    
    
    
    // ── Private helpers ────────────────────────────────────────────

    private static Image loadImageAsGray64(File file) throws Exception {
        BufferedImage bImg = ImageIO.read(file);
        if (bImg == null) throw new java.io.IOException("Image illisible : " + file.getName());
        int size = 64;
        BufferedImage small = new BufferedImage(size, size, BufferedImage.TYPE_BYTE_GRAY);
        java.awt.Graphics2D g = small.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                           java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(bImg, 0, 0, size, size, null);
        g.dispose();
        double[][] pixels = new double[size][size];
        for (int row = 0; row < size; row++)
            for (int col = 0; col < size; col++)
                pixels[row][col] = small.getRaster().getSample(col, row, 0);
        return new Image(0, size, size, pixels);
    }

    private static void startDaemonThread(Task<?> task, String name) {
        Thread t = new Thread(task, name);
        t.setDaemon(true);
        t.start();
    }
}