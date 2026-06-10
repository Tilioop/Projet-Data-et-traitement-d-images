package ui.views;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

import app.DataSet;
import app.Person;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Window;

/**
 * View for managing the face database.
 * Displays the list of registered persons and allows adding,
 * removing, or exporting them via the side panel.
 */
public class DatabaseView {

    // ── Noms des colonnes du tableau ───────────────────────────────

    private static final String[] TABLE_COLS = {"NOM", "ID", "FORMAT", "ACTIONS"};

    // ── Fields ─────────────────────────────────────────────────────

    private final HBox              root;
    private final DataSet           dataset;
    private final List<Person>      people;
    private VBox              list;
    private final Label             countVisages;
    private final Label             subtitle;
    private final Consumer<Runnable> onModelRefresh;
    private final List<Person>              selected       = new ArrayList<>();

    // Deferred retrain state
    private boolean pendingRetrain = false;
    private boolean retraining     = false;
    private Button  btnSupprimer;

    // ── Constructor ────────────────────────────────────────────────

    /**
     * Builds the database management view.
     *
     * @param dataset        the dataset containing persons and images
     * @param owner          the parent window for file dialogs
     * @param onModelRefresh callback triggered after an addition or deletion,
     *                       with a {@link Runnable} to call once retraining is complete
     */
    public DatabaseView(DataSet dataset, Window owner, Consumer<Runnable> onModelRefresh) {
        if (dataset == null) throw new IllegalArgumentException("dataset is null");
        this.dataset        = dataset;
        this.people         = dataset.getPeople();
        this.onModelRefresh = onModelRefresh;

        countVisages = new Label(String.valueOf(people.size()));
        countVisages.getStyleClass().add("db-counter-num");

        subtitle = new Label(people.size() + " visages enregistrés");
        subtitle.getStyleClass().add("db-subtitle");

        btnSupprimer = buildSideBtn("Supprimer (0)", "#DC143C", "white", true);
        VBox sidebar   = buildSidebar(owner, btnSupprimer);
        VBox mainPanel = buildMainPanel();

        root = new HBox(sidebar, mainPanel);
        HBox.setHgrow(mainPanel, Priority.ALWAYS);

        bindActions(owner, btnSupprimer);
    }

    // ── Public API ─────────────────────────────────────────────────

    /** Returns the root JavaFX node of this view. */
    public Node getRoot() { return root; }

    /**
     * Triggers retraining if changes are pending.
     * Called by {@link ui.MainWindow} when the user leaves this view.
     */
    public void autoSaveIfPending() {
        if (pendingRetrain && !retraining) applyRetrain();
    }

    // ── Private — layout builders ──────────────────────────────────

    private VBox buildSidebar(Window owner, Button btnSupprimer) {
        Label countVisagesLbl = new Label("Visages");
        countVisagesLbl.getStyleClass().add("db-counter-lbl");

        VBox countBox1 = new VBox(0, countVisages, countVisagesLbl);
        countBox1.setAlignment(Pos.CENTER);

        HBox counters = new HBox(16, countBox1);
        counters.setAlignment(Pos.CENTER);
        counters.setPadding(new Insets(10, 0, 10, 0));

        TextField searchField = new TextField();
        searchField.setPromptText("Rechercher...");
        searchField.getStyleClass().add("db-search-field");
        searchField.setMaxWidth(Double.MAX_VALUE);

        Button btnAjouter  = buildSideBtn("+ Ajouter un visage",  "#4FD1C5", "white",   true);
        Button btnExporter = buildSideBtn("Exporter la base",      "white",   "#4A5568", false);
        Button btnImporter = buildSideBtn("Importer des visages",  "white",   "#4A5568", false);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox bar = new VBox(12, counters, new Separator(), searchField,
                new Separator(), btnAjouter, btnSupprimer, new Separator(),
                btnExporter, btnImporter, spacer);
        bar.setPadding(new Insets(16, 14, 16, 14));
        bar.setPrefWidth(170);
        bar.setMinWidth(170);
        bar.setMaxWidth(170);
        bar.getStyleClass().add("db-sidebar");

        searchField.textProperty().addListener((obs, old, val) -> {
            list.getChildren().clear();
            String q = val.toLowerCase().trim();
            people.stream()
                .filter(p -> (p.getFirstName() + " " + p.getLastName()).toLowerCase().contains(q))
                .forEach(p -> list.getChildren().add(buildRow(p, btnSupprimer)));
            if (list.getChildren().isEmpty()) {
                Label empty = new Label("Aucun résultat pour \"" + val + "\".");
                empty.getStyleClass().add("db-empty");
                list.getChildren().add(empty);
            }
        });

        btnAjouter.setOnAction(e  -> handleAjouter(owner));
        btnExporter.setOnAction(e -> handleExporter(owner));
        btnImporter.setOnAction(e -> handleImporter(owner));

        return bar;
    }

    private VBox buildMainPanel() {
        Label title = new Label("Base de Référence");
        title.getStyleClass().add("db-title");

        HBox titleRow = new HBox(8, new VBox(2, title, subtitle));
        titleRow.setAlignment(Pos.CENTER_LEFT);

        list = new VBox(6);
        list.setPadding(new Insets(0, 0, 8, 0));
        list.getStyleClass().add("db-list");
        refreshList();

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color:transparent;-fx-background:transparent;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        VBox panel = new VBox(14, titleRow, buildTableHeader(), scroll);
        panel.setPadding(new Insets(24));
        panel.getStyleClass().add("db-view");
        HBox.setHgrow(panel, Priority.ALWAYS);
        return panel;
    }

    private HBox buildTableHeader() {
        double[] widths = {260, 120, 100, 120};
        HBox header = new HBox();
        header.setPadding(new Insets(6, 14, 6, 14));
        header.getStyleClass().add("db-header-row");
        for (int i = 0; i < TABLE_COLS.length; i++) {
            Label lbl = new Label(TABLE_COLS[i]);
            lbl.getStyleClass().add("db-header-col");
            lbl.setMinWidth(widths[i]);
            lbl.setPrefWidth(widths[i]);
            header.getChildren().add(lbl);
        }
        return header;
    }

    private HBox buildRow(Person p, Button supprimerBtn) {
        CheckBox cb = new CheckBox();
        cb.selectedProperty().addListener((obs, old, val) -> {
            if (val) selected.add(p); else selected.remove(p);
            if (supprimerBtn != null)
                supprimerBtn.setText("Supprimer (" + selected.size() + ")");
        });

        Node thumb = buildThumb(findFirstImage(p));

        Label name = new Label(p.getFirstName() + " " + p.getLastName());
        name.getStyleClass().add("db-name");
        name.setMinWidth(200);

        Label id = new Label(String.valueOf(p.getId()));
        id.getStyleClass().add("db-id");
        id.setMinWidth(120);

        Label format = new Label("150×150");
        format.getStyleClass().add("db-row-col");
        format.setMinWidth(100);

        Button btnView = new Button("Voir");
        btnView.getStyleClass().add("db-btn-view");
        btnView.setOnAction(e -> showPersonDialog(p));

        HBox nameBox = new HBox(8, cb, thumb, name);
        nameBox.setAlignment(Pos.CENTER_LEFT);
        nameBox.setMinWidth(260);

        HBox row = new HBox(0, nameBox, id, format, btnView);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(8, 14, 8, 14));
        row.getStyleClass().add("db-row");
        return row;
    }

    private static Node buildThumb(Image img) {
        if (img != null && !img.isError()) {
            ImageView iv = new ImageView(img);
            iv.setFitWidth(36);
            iv.setFitHeight(36);
            iv.setPreserveRatio(true);
            Rectangle clip = new Rectangle(36, 36);
            clip.setArcWidth(8);
            clip.setArcHeight(8);
            iv.setClip(clip);
            return iv;
        }
        Region r = new Region();
        r.setPrefSize(36, 36);
        r.setMinSize(36, 36);
        r.getStyleClass().add("db-thumb-blank");
        return r;
    }

    private static Button buildSideBtn(String text, String bgColor, String textColor, boolean bold) {
        Button btn = new Button(text);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setStyle("-fx-background-color:" + bgColor + ";-fx-text-fill:" + textColor + ";"
            + "-fx-font-size:12px;-fx-font-weight:" + (bold ? "bold" : "normal") + ";"
            + "-fx-background-radius:7;"
            + "-fx-border-color:" + (bgColor.equals("white") ? "#E2E8F0" : bgColor) + ";"
            + "-fx-border-width:1;-fx-border-radius:7;-fx-padding:7 10;"
            + "-fx-cursor:hand;-fx-alignment:CENTER-LEFT;");
        return btn;
    }

    // ── Private — retrain management ───────────────────────────────

    /**
     * Marks that a retrain is needed. Does not trigger retraining immediately.
     */
    private void markPendingRetrain() {
        pendingRetrain = true;
    }

    private void applyRetrain() {
        if (retraining || !pendingRetrain || onModelRefresh == null) return;
        retraining     = true;
        pendingRetrain = false;
        onModelRefresh.accept(() -> retraining = false);
    }

    // ── Private — actions ──────────────────────────────────────────

    private void bindActions(Window owner, Button btnSupprimer) {
        btnSupprimer.setOnAction(e -> {
            if (selected.isEmpty()) return;
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Supprimer " + selected.size() + " personne(s) ?",
                ButtonType.YES, ButtonType.CANCEL);
            confirm.setHeaderText("Confirmation");
            confirm.showAndWait().filter(b -> b == ButtonType.YES).ifPresent(b -> {
                selected.forEach(p -> dataset.getImages().removeIf(img -> img.getId() == p.getId()));
                people.removeAll(selected);
                selected.clear();
                refreshList();
                updateCounters();
                btnSupprimer.setText("Supprimer (0)");
                markPendingRetrain();
            });
        });
    }

    private void handleAjouter(Window owner) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Sélectionner une image");
        fc.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("Images", "*.jpg", "*.jpeg", "*.png", "*.pgm"));
        File file = fc.showOpenDialog(owner);
        if (file == null) return;

        Dialog<String[]> dialog = new Dialog<>();
        dialog.setTitle("Ajouter une personne");
        dialog.setHeaderText("Renseignez le prénom et le nom");

        TextField tfPrenom = new TextField();
        tfPrenom.setPromptText("Prénom");
        TextField tfNom = new TextField();
        tfNom.setPromptText("Nom");

        VBox form = new VBox(8, new Label("Prénom :"), tfPrenom, new Label("Nom :"), tfNom);
        form.setPadding(new Insets(10));
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.setResultConverter(bt -> bt == ButtonType.OK
            ? new String[]{tfPrenom.getText().trim(), tfNom.getText().trim()} : null);

        dialog.showAndWait().ifPresent(parts -> {
            if (parts[0].isEmpty() || parts[1].isEmpty()) return;

            String fn = capitalize(parts[0]), ln = capitalize(parts[1]);
            if (personExists(fn, ln)) {
                new Alert(Alert.AlertType.WARNING,
                    fn + " " + ln + " existe déjà dans la base.").showAndWait();
                return;
            }

            try {
                Person added = dataset.addPersonWithImages(fn, ln, List.of(file));
                copyImageToPersonFolder(file, added);
                refreshList();
                updateCounters();
                markPendingRetrain();
            } catch (IOException ex) {
                new Alert(Alert.AlertType.ERROR, "Erreur : " + ex.getMessage()).showAndWait();
            }
        });
    }

    private void handleExporter(Window owner) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Exporter la base");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        fc.setInitialFileName("base_visages.csv");
        File out = fc.showSaveDialog(owner);
        if (out == null) return;
        try (FileWriter fw = new FileWriter(out)) {
            fw.write("id,prenom,nom,dossier\n");
            for (Person p : people)
                fw.write(p.getId() + "," + p.getFirstName() + ","
                       + p.getLastName() + "," + p.getPath() + "\n");
            new Alert(Alert.AlertType.INFORMATION,
                "Export réussi : " + out.getAbsolutePath()).showAndWait();
        } catch (Exception ex) {
            new Alert(Alert.AlertType.ERROR, "Erreur : " + ex.getMessage()).showAndWait();
        }
    }

    private void handleImporter(Window owner) {
        DirectoryChooser dc = new DirectoryChooser();
        dc.setTitle("Sélectionner un dossier contenant des images (prenom_nom)");
        File dir = dc.showDialog(owner);
        if (dir == null) return;

        String[] parts = dir.getName().split("_", 2);
        if (parts.length < 2) {
            new Alert(Alert.AlertType.WARNING,
                "Nom de dossier invalide. Format attendu : prenom_nom.").showAndWait();
            return;
        }

        String fn = capitalize(parts[0]), ln = capitalize(parts[1]);
        if (personExists(fn, ln)) {
            new Alert(Alert.AlertType.WARNING,
                fn + " " + ln + " existe déjà dans la base.").showAndWait();
            return;
        }

        try {
            dataset.addPersonWithFolder(fn, ln, dir.getAbsolutePath());
            refreshList();
            updateCounters();
            markPendingRetrain();
            new Alert(Alert.AlertType.INFORMATION,
                fn + " " + ln + " importé(e) avec succès.").showAndWait();
        } catch (IOException ex) {
            new Alert(Alert.AlertType.ERROR, "Erreur : " + ex.getMessage()).showAndWait();
        }
    }

    private void showPersonDialog(Person p) {
        Image big = findImage(p, 200);
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(p.getFirstName() + " " + p.getLastName());
        alert.setHeaderText(p.getFirstName() + " " + p.getLastName() + "  —  ID #" + p.getId());
        if (big != null && !big.isError()) {
            ImageView iv = new ImageView(big);
            iv.setFitWidth(200);
            iv.setFitHeight(200);
            iv.setPreserveRatio(true);
            alert.setGraphic(iv);
        }
        alert.setContentText("Dossier : " + p.getPath());
        alert.showAndWait();
    }

    // ── Private — list management ──────────────────────────────────

    private void refreshList() {
        list.getChildren().clear();
        if (people.isEmpty()) {
            Label empty = new Label("Aucune personne dans la base de données.");
            empty.getStyleClass().add("db-empty");
            list.getChildren().add(empty);
        } else {
            for (Person p : people)
                list.getChildren().add(buildRow(p, btnSupprimer));
        }
    }

    private void updateCounters() {
        countVisages.setText(String.valueOf(people.size()));
        subtitle.setText(people.size() + " visages enregistrés");
    }

    // ── Private — image lookup ─────────────────────────────────────

    private Image findFirstImage(Person p) {
        return findImage(p, 36);
    }

    private static Image findImage(Person p, int size) {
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
            return new Image(files[0].toURI().toString(), size, size, true, true);
        } catch (Exception ex) {
            return null;
        }
    }

    // ── Private — helpers ──────────────────────────────────────────

    private boolean personExists(String firstName, String lastName) {
        return people.stream().anyMatch(p ->
            p.getFirstName().equalsIgnoreCase(firstName)
            && p.getLastName().equalsIgnoreCase(lastName));
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase();
    }

    /**
     * Copies {@code src} into the person's folder, renaming it to
     * {@code firstname_lastname_0001.ext} so that {@link #findImage} can find it
     * on subsequent visits.
     */
    private static void copyImageToPersonFolder(File src, Person p) {
        File dir = new File(p.getPath());
        if (!dir.exists()) dir.mkdirs();
        String ext  = src.getName().contains(".")
                    ? src.getName().substring(src.getName().lastIndexOf('.'))
                    : ".jpg";
        String name = p.getFirstName().toLowerCase() + "_"
                    + p.getLastName().toLowerCase() + "_0001" + ext;
        try {
            Files.copy(src.toPath(), new File(dir, name).toPath(),
                       StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            System.err.println("Could not copy image to person folder: " + ex.getMessage());
        }
    }
}
