package ui;

import app.DataSet;
import app.FaceRecognizer;
import app.Image;
import app.Person;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.scene.layout.StackPane;
import javafx.scene.image.ImageView;
import javafx.geometry.Pos;
import javafx.stage.Stage;
import tools.ImageTools;
import ui.components.FooterBar;
import ui.components.NavBar;
import ui.views.DatabaseView;
import ui.views.HomeView;
import ui.views.ResultView;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

public class MainWindow {

    private final Stage      stage;
    private final BorderPane root;
    private final NavBar     navBar;

    // Backend
    private DataSet       dataset;
    private FaceRecognizer recognizer;
    private boolean        modelReady = false;

    // Seuil de distance : à ajuster selon votre dataset
    // (plus utilisé : seuils calculés automatiquement dans FaceRecognizer)

    public MainWindow(Stage stage) {
        this.stage = stage;
        this.root  = new BorderPane();
        
        navBar = new NavBar(this::showHomeView, this::showDatabaseView);
        root.setTop(navBar.getRoot());
        root.setBottom(new FooterBar().getRoot());

        Scene scene = new Scene(root, 900, 600);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        stage.setTitle("Reconnaissance Faciale – PCA");
        stage.setScene(scene);
        

        showHomeView();
        loadModelAsync();   // chargement en arrière-plan
    }

    public void show() { 
    	stage.setMinWidth(1000); // Minimum width in pixels
        stage.setMinHeight(800); // Minimum height in pixels
        stage.show(); 
        }

    // ──────────────────────────────────────────────────────────────
    //  Chargement du modèle en arrière-plan
    // ──────────────────────────────────────────────────────────────

    private void loadModelAsync() {
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                dataset    = new DataSet("DataSets/original");
                // sensitivity : multiplicateur seuils (1.0=strict, 2.0=recommandé)
                // varianceRatio : variance retenue pour K (0.90=moins d'eigenfaces, 0.99=plus)
                recognizer = new FaceRecognizer(dataset, 2.0, 0.95	);
                recognizer.train();
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            modelReady = true;
            Platform.runLater(() -> navBar.updatePersonCount(dataset.getPeople().size()));
            System.out.println("Modèle prêt. " + dataset);
            // Rafraîchit l'affichage courant pour activer le bouton Identifier
            showHomeView();
        });

        task.setOnFailed(e -> {
            System.err.println("Échec du chargement du modèle : "
                             + task.getException().getMessage());
            task.getException().printStackTrace();
            modelReady = false;
        });

        Thread t = new Thread(task, "ModelLoader");
        t.setDaemon(true);
        t.start();
    }

    // ──────────────────────────────────────────────────────────────
    //  Navigation
    // ──────────────────────────────────────────────────────────────

    private void showHomeView() {
        navBar.setActiveComparer();
        root.setCenter(new HomeView(stage, this::onImageSelected).getRoot());
    }

    private void showDatabaseView() {
        navBar.setActiveDatabase();
        if (dataset == null || recognizer == null) {
            showLoadingView("Modèle en cours de chargement…");
            return;
        }
        root.setCenter(new DatabaseView(dataset, stage, this::retrainModelAsync).getRoot());
    }

    // ──────────────────────────────────────────────────────────────
    //  Traitement d'une image sélectionnée
    // ──────────────────────────────────────────────────────────────

    private void onImageSelected(File file) {
        navBar.setActiveComparer();

        if (!modelReady) {
            // Modèle encore en cours de chargement : affiche un spinner
            showLoadingView("Modèle en cours de chargement…");
            return;
        }

        // Affiche un spinner pendant le calcul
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

                Image img = new Image(0, w, h, pixels);
                return recognizer.evaluate(img);
            }
        };

        task.setOnSucceeded(e -> {
            FaceRecognizer.RobustResult result = task.getValue();
            List<FaceRecognizer.Match> matches = result.recognized ? result.matches : null;
            Platform.runLater(() ->
                root.setCenter(new ResultView(file, matches).getRoot()));
        });

        task.setOnFailed(e -> {
            task.getException().printStackTrace();
            Platform.runLater(() ->
                root.setCenter(new ResultView(file, null).getRoot()));
        });

        Thread t = new Thread(task, "Recognizer");
        t.setDaemon(true);
        t.start();
    }

    // ──────────────────────────────────────────────────────────────
    //  Vue de chargement générique
    // ──────────────────────────────────────────────────────────────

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

    // ──────────────────────────────────────────────────────────────
    //  Mise à jour du modèle après modification de la base
    // ──────────────────────────────────────────────────────────────

    private void retrainModelAsync() {
        if (dataset == null || recognizer == null) {
            System.err.println("Impossible de recalculer : modèle non initialisé.");
            return;
        }

        modelReady = false;
        showLoadingView("Mise à jour du modèle…");

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                recognizer.train();
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            modelReady = true;
            Platform.runLater(() -> navBar.updatePersonCount(dataset.getPeople().size()));
            System.out.println("Modèle mis à jour. " + dataset);
            showDatabaseView();
        });

        task.setOnFailed(e -> {
            System.err.println("Échec de la mise à jour du modèle : "
                             + task.getException().getMessage());
            task.getException().printStackTrace();
            modelReady = false;
            showDatabaseView();
        });

        Thread t = new Thread(task, "ModelRetrain");
        t.setDaemon(true);
        t.start();
    }
}
