package ui.views;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;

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
import javafx.stage.Stage;
import javafx.stage.Window;

public class DatabaseView {

    private final HBox root;

    // References mutables pour mise a jour dynamique
    private final DataSet           dataset;
    private final List<Person>      people;
    private final VBox              list;
    private final Label             countVisages;
    private final Label             subtitle;
    private final Label             btnSupprimer;
    private final List<Person>      selected = new ArrayList<>();
    private final Runnable          onModelRefresh;

    public DatabaseView(DataSet dataset, Window owner, Runnable onModelRefresh) {
        if (dataset == null) throw new IllegalArgumentException("dataset is null");
        this.dataset = dataset;
        this.people = dataset.getPeople();
        this.onModelRefresh = onModelRefresh;

        // ── Bandeau gauche ───────────────────────────────────────────

        countVisages = new Label(String.valueOf(people.size()));
        countVisages.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #2D3748;");
        Label countVisagesLbl = new Label("Visages");
        countVisagesLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #718096;");

        Label countEigen = new Label("20");
        countEigen.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #2D3748;");
        Label countEigenLbl = new Label("Eigenfaces");
        countEigenLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #718096;");

        VBox countBox1 = new VBox(0, countVisages, countVisagesLbl); countBox1.setAlignment(Pos.CENTER);
        VBox countBox2 = new VBox(0, countEigen,   countEigenLbl);   countBox2.setAlignment(Pos.CENTER);

        HBox counters = new HBox(16, countBox1, countBox2);
        counters.setAlignment(Pos.CENTER);
        counters.setPadding(new Insets(10, 0, 10, 0));

        TextField searchField = new TextField();
        searchField.setPromptText("Rechercher...");
        searchField.setStyle("-fx-background-color:white;-fx-border-color:#E2E8F0;"
            + "-fx-border-radius:6;-fx-background-radius:6;-fx-padding:6 10;-fx-font-size:12px;");
        searchField.setMaxWidth(Double.MAX_VALUE);

        Button btnAjouter   = buildSideBtn("+ Ajouter un visage",  "#4FD1C5", "white",   true);
        btnSupprimer        = new Label("Supprimer (0)");           // mis a jour dynamiquement
        Button btnSupprimerBtn = buildSideBtn("Supprimer (0)",      "white",   "#718096", false);
        Button btnExporter  = buildSideBtn("Exporter la base",      "white",   "#4A5568", false);
        Button btnImporter  = buildSideBtn("Importer des visages",  "white",   "#4A5568", false);

        Region spacer = new Region(); VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox sidebar = new VBox(12, counters, new Separator(), searchField, new Separator(),
                btnAjouter, btnSupprimerBtn, new Separator(), btnExporter, btnImporter, spacer);
        sidebar.setPadding(new Insets(16, 14, 16, 14));
        sidebar.setPrefWidth(170); sidebar.setMinWidth(170); sidebar.setMaxWidth(170);
        sidebar.setStyle("-fx-background-color:white;-fx-border-color:#E2E8F0;-fx-border-width:0 1 0 0;");

        // ── Panneau principal ────────────────────────────────────────

        Label title = new Label("Base de R\u00e9f\u00e9rence");
        title.getStyleClass().add("db-title");

        subtitle = new Label(people.size() + " visages enregistr\u00e9s");
        subtitle.setStyle("-fx-font-size:12px;-fx-text-fill:#A0AEC0;");

        Label pcaBadge = new Label("PCA \u00b7 k=20 composantes");
        pcaBadge.setStyle("-fx-background-color:#FFFFF0;-fx-border-color:#F6E05E;-fx-border-width:1;"
            + "-fx-border-radius:20;-fx-background-radius:20;-fx-padding:3 12;"
            + "-fx-font-size:11px;-fx-text-fill:#744210;");

        Region hSpacer = new Region(); HBox.setHgrow(hSpacer, Priority.ALWAYS);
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

        VBox mainPanel = new VBox(14, titleRow, buildTableHeader(), scroll);
        mainPanel.setPadding(new Insets(24));
        mainPanel.getStyleClass().add("db-view");
        HBox.setHgrow(mainPanel, Priority.ALWAYS);

        root = new HBox(sidebar, mainPanel);
        HBox.setHgrow(mainPanel, Priority.ALWAYS);

        // ── Actions des boutons ──────────────────────────────────────

        // Recherche en temps reel
        searchField.textProperty().addListener((obs, old, val) -> {
            list.getChildren().clear();
            String q = val.toLowerCase().trim();
            people.stream()
                .filter(p -> (p.getFirstName() + " " + p.getLastName()).toLowerCase().contains(q))
                .forEach(p -> list.getChildren().add(buildRow(p, btnSupprimerBtn)));
            if (list.getChildren().isEmpty()) {
                Label empty = new Label("Aucun r\u00e9sultat pour \"" + val + "\".");
                empty.getStyleClass().add("db-empty");
                list.getChildren().add(empty);
            }
        });

        // Ajouter : choisir une image pour une nouvelle personne
        btnAjouter.setOnAction(e -> {
            // Dialogue : prenom + nom
            Dialog<String[]> dialog = new Dialog<>();
            dialog.setTitle("Ajouter une personne");
            dialog.setHeaderText("Renseignez le pr\u00e9nom et le nom");

            TextField tfPrenom = new TextField(); tfPrenom.setPromptText("Pr\u00e9nom");
            TextField tfNom    = new TextField(); tfNom.setPromptText("Nom");
            VBox form = new VBox(8, new Label("Pr\u00e9nom :"), tfPrenom, new Label("Nom :"), tfNom);
            form.setPadding(new Insets(10));
            dialog.getDialogPane().setContent(form);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            dialog.setResultConverter(bt -> bt == ButtonType.OK
                ? new String[]{tfPrenom.getText().trim(), tfNom.getText().trim()} : null);

            dialog.showAndWait().ifPresent(parts -> {
                if (parts[0].isEmpty() || parts[1].isEmpty()) return;

                FileChooser fc = new FileChooser();
                fc.setTitle("S\u00e9lectionner une image pour " + parts[0] + " " + parts[1]);
                fc.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Images", "*.jpg", "*.jpeg", "*.png", "*.pgm")
                );
                File file = fc.showOpenDialog(owner);
                if (file == null) return;

                try {
                    dataset.addPersonWithImages(parts[0], parts[1], java.util.List.of(file));
                    refreshList();
                    updateCounters();
                    triggerModelRefresh();
                } catch (IOException ex) {
                    new Alert(Alert.AlertType.ERROR, "Erreur : " + ex.getMessage()).showAndWait();
                }
            });
        });

        // Supprimer les personnes cochees
        btnSupprimerBtn.setOnAction(e -> {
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
                btnSupprimerBtn.setText("Supprimer (0)");
            });
        });

        // Exporter : ecrit un CSV dans un fichier choisi
        btnExporter.setOnAction(e -> {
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
                    "Export r\u00e9ussi : " + out.getAbsolutePath()).showAndWait();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Erreur : " + ex.getMessage()).showAndWait();
            }
        });

        // Importer : choisir un dossier → chaque sous-dossier = une personne (prenom_nom)
        btnImporter.setOnAction(e -> {
            DirectoryChooser dc = new DirectoryChooser();
            dc.setTitle("Dossier racine \u00e0 importer (sous-dossiers prenom_nom)");
            File dir = dc.showDialog(owner);
            if (dir == null) return;
            File[] subs = dir.listFiles(File::isDirectory);
            if (subs == null || subs.length == 0) {
                // Pas de sous-dossier : on tente d'importer le dossier lui-même
                String[] parts = dir.getName().split("_", 2);
                if (parts.length < 2) {
                    new Alert(Alert.AlertType.WARNING,
                        "Aucun sous-dossier trouv\u00e9 et nom du dossier invalide (format prenom_nom).")
                        .showAndWait();
                    return;
                }
                String fn = capitalize(parts[0]), ln = capitalize(parts[1]);
                boolean exists = people.stream().anyMatch(
                    p -> p.getFirstName().equalsIgnoreCase(fn) && p.getLastName().equalsIgnoreCase(ln));
                if (exists) {
                    new Alert(Alert.AlertType.INFORMATION,
                        "Cette personne existe d\u00e9j\u00e0 dans la base.").showAndWait();
                    return;
                }
                try {
                    dataset.addPersonWithFolder(fn, ln, dir.getAbsolutePath());
                    refreshList();
                    updateCounters();
                    triggerModelRefresh();
                    new Alert(Alert.AlertType.INFORMATION,
                        "1 personne import\u00e9e depuis le dossier s\u00e9lectionn\u00e9.").showAndWait();
                } catch (IOException ex) {
                    new Alert(Alert.AlertType.ERROR, "Erreur : " + ex.getMessage()).showAndWait();
                }
                return;
            }
            int added = 0;
            int skipped = 0;
            for (File sub : subs) {
                String[] parts = sub.getName().split("_", 2);
                if (parts.length < 2) { skipped++; continue; }
                String fn = capitalize(parts[0]), ln = capitalize(parts[1]);
                boolean exists = people.stream().anyMatch(
                    p -> p.getFirstName().equalsIgnoreCase(fn) && p.getLastName().equalsIgnoreCase(ln));
                if (exists) {
                    skipped++;
                    continue;
                }
                try {
                    dataset.addPersonWithFolder(fn, ln, sub.getAbsolutePath());
                    added++;
                } catch (IOException ex) {
                    skipped++;
                }
            }
            refreshList();
            updateCounters();
            if (added > 0) {
                triggerModelRefresh();
            }
            String msg = added + " personne(s) import\u00e9e(s).";
            if (skipped > 0) msg += " " + skipped + " dossier(s) ignor\u00e9(s).";
            new Alert(Alert.AlertType.INFORMATION, msg).showAndWait();
        });
    }

    // ── Rafraichit la liste ───────────────────────────────────────

    private void refreshList() {
        list.getChildren().clear();
        if (people.isEmpty()) {
            Label empty = new Label("Aucune personne dans la base de donn\u00e9es.");
            empty.getStyleClass().add("db-empty");
            list.getChildren().add(empty);
        } else {
            // Bouton supprimer factice pour passer la reference — cree une fois en dehors
            // On remet a jour le vrai bouton via updateCounters()
            for (Person p : people)
                list.getChildren().add(buildRow(p, null));
        }
    }

    private void updateCounters() {
        countVisages.setText(String.valueOf(people.size()));
        subtitle.setText(people.size() + " visages enregistr\u00e9s");
    }

    // ── Image de la personne ──────────────────────────────────────

    private Image findFirstImage(Person p) {
        File dir = new File(p.getPath());
        if (!dir.exists() || !dir.isDirectory()) return null;
        String fn = p.getFirstName().toLowerCase(), ln = p.getLastName().toLowerCase();
        File[] files = dir.listFiles(f -> {
            String n = f.getName().toLowerCase();
            return (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png"))
                && n.startsWith(fn + "_" + ln);
        });
        if (files == null || files.length == 0)
            files = dir.listFiles(f -> { String n = f.getName().toLowerCase();
                return n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png"); });
        if (files == null || files.length == 0) return null;
        Arrays.sort(files, (a, b) -> a.getName().compareTo(b.getName()));
        try { return new Image(files[0].toURI().toString(), 36, 36, true, true); }
        catch (Exception ex) { return null; }
    }

    // ── En-tete tableau ──────────────────────────────────────────

    private HBox buildTableHeader() {
        HBox header = new HBox();
        header.setPadding(new Insets(6, 14, 6, 14));
        header.setStyle("-fx-background-color:#EDF2F7;-fx-background-radius:6;");
        String[] cols   = {"NOM", "ID", "DATE", "FORMAT", "ACTIONS"};
        double[] widths = {260, 120, 140, 100, 120};
        for (int i = 0; i < cols.length; i++) {
            Label lbl = new Label(cols[i]);
            lbl.setStyle("-fx-font-size:11px;-fx-font-weight:bold;-fx-text-fill:#718096;");
            lbl.setMinWidth(widths[i]); lbl.setPrefWidth(widths[i]);
            header.getChildren().add(lbl);
        }
        return header;
    }

    // ── Ligne personne ────────────────────────────────────────────

    private HBox buildRow(Person p, Button supprimerBtn) {
        // Checkbox selection
        CheckBox cb = new CheckBox();
        cb.selectedProperty().addListener((obs, old, val) -> {
            if (val) selected.add(p); else selected.remove(p);
            // Met a jour le label du bouton supprimer si disponible
            if (supprimerBtn != null)
                supprimerBtn.setText("Supprimer (" + selected.size() + ")");
        });

        // Miniature
        Node thumb;
        Image img = findFirstImage(p);
        if (img != null && !img.isError()) {
            ImageView iv = new ImageView(img);
            iv.setFitWidth(36); iv.setFitHeight(36); iv.setPreserveRatio(true);
            Rectangle clip = new Rectangle(36, 36); clip.setArcWidth(8); clip.setArcHeight(8);
            iv.setClip(clip); thumb = iv;
        } else {
            Region r = new Region(); r.setPrefSize(36, 36); r.setMinSize(36, 36);
            r.setStyle("-fx-background-color:linear-gradient(to bottom,#718096,#4A5568);"
                     + "-fx-background-radius:6;");
            thumb = r;
        }

        Label name = new Label(p.getFirstName() + " " + p.getLastName());
        name.getStyleClass().add("db-name"); name.setMinWidth(200);

        Label id = new Label(String.valueOf(p.getId()));
        id.getStyleClass().add("db-id"); id.setMinWidth(120);

        Label date = new Label("\u2014");
        date.setStyle("-fx-text-fill:#718096;-fx-font-size:12px;"); date.setMinWidth(140);

        Label format = new Label("150\u00d7150");
        format.setStyle("-fx-text-fill:#718096;-fx-font-size:12px;"); format.setMinWidth(100);

        // Bouton Voir : ouvre une alerte avec l'image en grand
        Button btnView = new Button("Voir");
        btnView.setStyle("-fx-background-color:#4FD1C5;-fx-text-fill:white;"
            + "-fx-background-radius:5;-fx-font-size:11px;-fx-padding:4 8;-fx-cursor:hand;");
        btnView.setOnAction(e -> {
            Image big = findBigImage(p);
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(p.getFirstName() + " " + p.getLastName());
            alert.setHeaderText(p.getFirstName() + " " + p.getLastName()
                + "  \u2014  ID #" + p.getId());
            if (big != null && !big.isError()) {
                ImageView iv = new ImageView(big);
                iv.setFitWidth(200); iv.setFitHeight(200); iv.setPreserveRatio(true);
                alert.setGraphic(iv);
            }
            alert.setContentText("Dossier : " + p.getPath());
            alert.showAndWait();
        });

        // Bouton Suppr. : supprime uniquement cette personne
        Button btnDel = new Button("Suppr.");
        btnDel.setStyle("-fx-background-color:#FC8181;-fx-text-fill:white;"
            + "-fx-background-radius:5;-fx-font-size:11px;-fx-padding:4 8;-fx-cursor:hand;");
        btnDel.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Supprimer " + p.getFirstName() + " " + p.getLastName() + " ?",
                ButtonType.YES, ButtonType.CANCEL);
            confirm.setHeaderText("Confirmation");
            confirm.showAndWait().filter(b -> b == ButtonType.YES).ifPresent(b -> {
                people.remove(p);
                selected.remove(p);
                refreshList();
                updateCounters();
            });
        });

        HBox actions = new HBox(6, btnView, btnDel);
        actions.setAlignment(Pos.CENTER_LEFT);

        HBox nameBox = new HBox(8, cb, thumb, name);
        nameBox.setAlignment(Pos.CENTER_LEFT); nameBox.setMinWidth(260);

        HBox row = new HBox(0, nameBox, id, date, format, actions);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(8, 14, 8, 14));
        row.getStyleClass().add("db-row");
        return row;
    }

    private Image findBigImage(Person p) {
        File dir = new File(p.getPath());
        if (!dir.exists() || !dir.isDirectory()) return null;
        String fn = p.getFirstName().toLowerCase(), ln = p.getLastName().toLowerCase();
        File[] files = dir.listFiles(f -> {
            String n = f.getName().toLowerCase();
            return (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png"))
                && n.startsWith(fn + "_" + ln);
        });
        if (files == null || files.length == 0)
            files = dir.listFiles(f -> { String n = f.getName().toLowerCase();
                return n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png"); });
        if (files == null || files.length == 0) return null;
        Arrays.sort(files, (a, b) -> a.getName().compareTo(b.getName()));
        try { return new Image(files[0].toURI().toString(), 200, 200, true, true); }
        catch (Exception ex) { return null; }
    }

    // ── Bouton sidebar ────────────────────────────────────────────

    private Button buildSideBtn(String text, String bgColor, String textColor, boolean bold) {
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

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase();
    }

    private void triggerModelRefresh() {
        if (onModelRefresh != null) onModelRefresh.run();
    }

    public Node getRoot() { return root; }
}
