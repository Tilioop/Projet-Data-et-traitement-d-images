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

public class DatabaseView {

    // ── Constants ──────────────────────────────────────────────────

    private static final int    SIDEBAR_WIDTH     = 170;
    private static final int    SIDEBAR_SPACING   = 12;
    private static final int    THUMB_SIZE        = 36;
    private static final int    THUMB_ARC         = 8;
    private static final int    BIG_IMAGE_SIZE    = 200;
    private static final int    COUNTER_SPACING   = 16;
    private static final String STYLE_COUNTER_NUM = "-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #2D3748;";
    private static final String STYLE_COUNTER_LBL = "-fx-font-size: 11px; -fx-text-fill: #718096;";
    private static final String STYLE_SEARCH      = "-fx-background-color:white;-fx-border-color:#E2E8F0;"
                                                  + "-fx-border-radius:6;-fx-background-radius:6;"
                                                  + "-fx-padding:6 10;-fx-font-size:12px;";
    private static final String STYLE_SIDEBAR     = "-fx-background-color:white;-fx-border-color:#E2E8F0;"
                                                  + "-fx-border-width:0 1 0 0;";
    private static final String STYLE_SUBTITLE    = "-fx-font-size:12px;-fx-text-fill:#A0AEC0;";
    private static final String STYLE_PCA_BADGE   = "-fx-background-color:#FFFFF0;-fx-border-color:#F6E05E;"
                                                  + "-fx-border-width:1;-fx-border-radius:20;"
                                                  + "-fx-background-radius:20;-fx-padding:3 12;"
                                                  + "-fx-font-size:11px;-fx-text-fill:#744210;";
    private static final String STYLE_HEADER_COL  = "-fx-font-size:11px;-fx-font-weight:bold;-fx-text-fill:#718096;";
    private static final String STYLE_HEADER_ROW  = "-fx-background-color:#EDF2F7;-fx-background-radius:6;";
    private static final String STYLE_THUMB_BLANK = "-fx-background-color:linear-gradient(to bottom,#718096,#4A5568);"
                                                  + "-fx-background-radius:6;";
    private static final String STYLE_BTN_VIEW    = "-fx-background-color:#4FD1C5;-fx-text-fill:white;"
                                                  + "-fx-background-radius:5;-fx-font-size:11px;"
                                                  + "-fx-padding:4 8;-fx-cursor:hand;";
    private static final String STYLE_BTN_DEL     = "-fx-background-color:#FC8181;-fx-text-fill:white;"
                                                  + "-fx-background-radius:5;-fx-font-size:11px;"
                                                  + "-fx-padding:4 8;-fx-cursor:hand;";
    private static final String STYLE_ROW_COL     = "-fx-text-fill:#718096;-fx-font-size:12px;";
    private static final String STYLE_APPLY_BTN   = "-fx-background-color:#E53E3E;-fx-text-fill:white;"
                                                  + "-fx-font-size:12px;-fx-font-weight:bold;"
                                                  + "-fx-background-radius:7;-fx-border-color:#E53E3E;"
                                                  + "-fx-border-width:1;-fx-border-radius:7;-fx-padding:7 10;"
                                                  + "-fx-cursor:hand;-fx-alignment:CENTER-LEFT;";

    private static final String[] TABLE_COLS   = {"NOM", "ID", "DATE", "FORMAT", "ACTIONS"};
    private static final double[] TABLE_WIDTHS = {260, 120, 140, 100, 120};

    // ── Fields ─────────────────────────────────────────────────────

    private final HBox              root;
    private final DataSet           dataset;
    private final List<Person>      people;
    private final Label             countVisages;
    private final Label             subtitle;
    private final Consumer<Runnable> onModelRefresh;
    private final List<Person>      selected       = new ArrayList<>();
    private 	  VBox              list;

    // Deferred retrain state
    private boolean pendingRetrain = false;
    private boolean retraining     = false;
    private Button  btnApply;
    private Button  btnSupprimer;
    private VBox    sidebar;

    // ── Constructor ────────────────────────────────────────────────

    public DatabaseView(DataSet dataset, Window owner, Consumer<Runnable> onModelRefresh) {
        if (dataset == null) throw new IllegalArgumentException("dataset is null");
        this.dataset        = dataset;
        this.people         = dataset.getPeople();
        this.onModelRefresh = onModelRefresh;

        countVisages = new Label(String.valueOf(people.size()));
        countVisages.setStyle(STYLE_COUNTER_NUM);

        subtitle = new Label(people.size() + " visages enregistrés");
        subtitle.setStyle(STYLE_SUBTITLE);

        btnSupprimer = buildSideBtn("Supprimer (0)", "white", "#718096", false);
        sidebar = buildSidebar(owner, btnSupprimer);
        VBox mainPanel = buildMainPanel();

        root = new HBox(sidebar, mainPanel);
        HBox.setHgrow(mainPanel, Priority.ALWAYS);

        bindActions(owner, btnSupprimer);
    }

    // ── Public API ─────────────────────────────────────────────────

    public Node getRoot() { return root; }

    // ── Private — layout builders ──────────────────────────────────

    private VBox buildSidebar(Window owner, Button btnSupprimer) {
        Label countVisagesLbl = new Label("Visages");
        countVisagesLbl.setStyle(STYLE_COUNTER_LBL);

        Label countEigen = new Label("20");
        countEigen.setStyle(STYLE_COUNTER_NUM);
        Label countEigenLbl = new Label("Eigenfaces");
        countEigenLbl.setStyle(STYLE_COUNTER_LBL);

        VBox countBox1 = new VBox(0, countVisages, countVisagesLbl);
        countBox1.setAlignment(Pos.CENTER);
        VBox countBox2 = new VBox(0, countEigen, countEigenLbl);
        countBox2.setAlignment(Pos.CENTER);

        HBox counters = new HBox(COUNTER_SPACING, countBox1, countBox2);
        counters.setAlignment(Pos.CENTER);
        counters.setPadding(new Insets(10, 0, 10, 0));

        TextField searchField = new TextField();
        searchField.setPromptText("Rechercher...");
        searchField.setStyle(STYLE_SEARCH);
        searchField.setMaxWidth(Double.MAX_VALUE);

        Button btnAjouter  = buildSideBtn("+ Ajouter un visage",  "#4FD1C5", "white",   true);
        Button btnExporter = buildSideBtn("Exporter la base",      "white",   "#4A5568", false);
        Button btnImporter = buildSideBtn("Importer des visages",  "white",   "#4A5568", false);

        btnApply = new Button("⚠ Appliquer les modifications");
        btnApply.setMaxWidth(Double.MAX_VALUE);
        btnApply.setStyle(STYLE_APPLY_BTN);
        btnApply.setVisible(false);
        btnApply.setManaged(false);
        btnApply.setOnAction(e -> applyRetrain());

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox bar = new VBox(SIDEBAR_SPACING, counters, new Separator(), searchField,
                new Separator(), btnAjouter, btnSupprimer, new Separator(),
                btnExporter, btnImporter, spacer, btnApply);
        bar.setPadding(new Insets(16, 14, 16, 14));
        bar.setPrefWidth(SIDEBAR_WIDTH);
        bar.setMinWidth(SIDEBAR_WIDTH);
        bar.setMaxWidth(SIDEBAR_WIDTH);
        bar.setStyle(STYLE_SIDEBAR);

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

        Label pcaBadge = new Label("PCA · k=20 composantes");
        pcaBadge.setStyle(STYLE_PCA_BADGE);

        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);

        HBox titleRow = new HBox(8, new VBox(2, title, subtitle), hSpacer, pcaBadge);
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
        HBox header = new HBox();
        header.setPadding(new Insets(6, 14, 6, 14));
        header.setStyle(STYLE_HEADER_ROW);
        for (int i = 0; i < TABLE_COLS.length; i++) {
            Label lbl = new Label(TABLE_COLS[i]);
            lbl.setStyle(STYLE_HEADER_COL);
            lbl.setMinWidth(TABLE_WIDTHS[i]);
            lbl.setPrefWidth(TABLE_WIDTHS[i]);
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

        Label date = new Label("—");
        date.setStyle(STYLE_ROW_COL);
        date.setMinWidth(140);

        Label format = new Label("150×150");
        format.setStyle(STYLE_ROW_COL);
        format.setMinWidth(100);

        Button btnView = new Button("Voir");
        btnView.setStyle(STYLE_BTN_VIEW);
        btnView.setOnAction(e -> showPersonDialog(p));

        Button btnDel = new Button("Suppr.");
        btnDel.setStyle(STYLE_BTN_DEL);
        btnDel.setOnAction(e -> confirmDeleteOne(p));

        HBox actions = new HBox(6, btnView, btnDel);
        actions.setAlignment(Pos.CENTER_LEFT);

        HBox nameBox = new HBox(8, cb, thumb, name);
        nameBox.setAlignment(Pos.CENTER_LEFT);
        nameBox.setMinWidth(260);

        HBox row = new HBox(0, nameBox, id, date, format, actions);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(8, 14, 8, 14));
        row.getStyleClass().add("db-row");
        return row;
    }

    private static Node buildThumb(Image img) {
        if (img != null && !img.isError()) {
            ImageView iv = new ImageView(img);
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
        r.setStyle(STYLE_THUMB_BLANK);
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
     * Marque qu'un retrain est nécessaire et affiche le bouton "Appliquer".
     * N'entraîne pas immédiatement.
     */
    private void markPendingRetrain() {
        pendingRetrain = true;
        btnApply.setVisible(true);
        btnApply.setManaged(true);
    }

    /**
     * Lance le retrain en background. Affiche un spinner inline dans la sidebar
     * et désactive les boutons pendant le calcul.
     */
    private void applyRetrain() {
        if (retraining || !pendingRetrain || onModelRefresh == null) return;

        retraining = true;
        pendingRetrain = false;
        btnApply.setVisible(false);
        btnApply.setManaged(false);

        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(28, 28);
        Label lbl = new Label("Entraînement…");
        lbl.setStyle("-fx-font-size:11px;-fx-text-fill:#718096;");
        HBox spinnerBox = new HBox(8, spinner, lbl);
        spinnerBox.setAlignment(Pos.CENTER_LEFT);
        spinnerBox.setPadding(new Insets(4, 0, 4, 0));

        setSidebarDisabled(true);
        sidebar.getChildren().add(spinnerBox);

        onModelRefresh.accept(() -> {
            sidebar.getChildren().remove(spinnerBox);
            setSidebarDisabled(false);
            retraining = false;
        });
    }

    private void setSidebarDisabled(boolean disabled) {
        sidebar.getChildren().forEach(n -> n.setDisable(disabled));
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
        Image big = findImage(p, BIG_IMAGE_SIZE);
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(p.getFirstName() + " " + p.getLastName());
        alert.setHeaderText(p.getFirstName() + " " + p.getLastName() + "  —  ID #" + p.getId());
        if (big != null && !big.isError()) {
            ImageView iv = new ImageView(big);
            iv.setFitWidth(BIG_IMAGE_SIZE);
            iv.setFitHeight(BIG_IMAGE_SIZE);
            iv.setPreserveRatio(true);
            alert.setGraphic(iv);
        }
        alert.setContentText("Dossier : " + p.getPath());
        alert.showAndWait();
    }

    private void confirmDeleteOne(Person p) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
            "Supprimer " + p.getFirstName() + " " + p.getLastName() + " ?",
            ButtonType.YES, ButtonType.CANCEL);
        confirm.setHeaderText("Confirmation");
        confirm.showAndWait().filter(b -> b == ButtonType.YES).ifPresent(b -> {
            people.remove(p);
            selected.remove(p);
            refreshList();
            updateCounters();
            markPendingRetrain();
        });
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
        return findImage(p, THUMB_SIZE);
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