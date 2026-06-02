package app;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Point d'entrée pour la démonstration en ligne de commande.
 *
 * Usage :
 *   java -cp bin app.Main                         → tests prédéfinis
 *   java -cp bin app.Main <chemin/vers/image.jpg>  → test sur image personnalisée
 */
public class Main {

    private static final String DATASET_PATH = "Tests/ImagesTest1";
    private static final double THRESHOLD     = Double.MAX_VALUE; // retourne toujours un résultat
    private static final int    TOP_N         = 3;

    // Quelques images du dataset pour les tests prédéfinis (train + requête)
    private static final String[] DEFAULT_TESTS = {
        "Tests/ImagesTest1/Abdullah_Gul_0009.jpg",
        "Tests/ImagesTest1/Adrien_Brody_0005.jpg",
        "Tests/ImagesTest1/Aaron_Sorkin_0001.jpg",
    };

    public static void main(String[] args) {
        printBanner();

        // ── 1. Chargement du dataset ──────────────────────────────────────────
        section("1. Chargement du dataset  →  " + DATASET_PATH);
        DataSet dataset;
        try {
            dataset = new DataSet(DATASET_PATH);
        } catch (IOException e) {
            System.err.println("[ERREUR] Impossible de charger le dataset : " + e.getMessage());
            return;
        }
        System.out.printf("  %d images chargées  |  %d personnes distinctes%n%n",
                dataset.getImages().size(), dataset.getPeople().size());

        // ── 2. Entraînement ACP ───────────────────────────────────────────────
        section("2. Entraînement  (ACP / Eigenfaces)");
        FaceRecognizer recognizer = new FaceRecognizer(dataset, THRESHOLD);
        long t0 = System.currentTimeMillis();
        recognizer.train();
        long elapsed = System.currentTimeMillis() - t0;
        System.out.printf("  Durée : %d ms%n%n", elapsed);

        // ── 3. Identification ─────────────────────────────────────────────────
        section("3. Tests d'identification");

        if (args.length > 0) {
            // Mode CLI : image passée en argument
            System.out.println("  Image fournie en argument :\n");
            identify(recognizer, args[0]);
        } else {
            // Mode démo : tests prédéfinis
            System.out.println("  Images de test prédéfinies :\n");
            for (String path : DEFAULT_TESTS) {
                identify(recognizer, path);
            }
        }

        System.out.println("=".repeat(60));
        System.out.println("  Fin de la démonstration.");
        System.out.println("=".repeat(60));
    }

    // ── Identification d'une image et affichage des résultats ─────────────────

    private static void identify(FaceRecognizer recognizer, String path) {
        System.out.println("  Fichier : " + path);
        File f = new File(path);
        if (!f.exists()) {
            System.out.println("  [ERREUR] Fichier introuvable.\n");
            return;
        }

        Image img;
        try {
            img = loadImage(f);
        } catch (IOException e) {
            System.out.println("  [ERREUR] Lecture impossible : " + e.getMessage() + "\n");
            return;
        }

        List<FaceRecognizer.Match> matches = recognizer.getTopMatches(img, TOP_N);

        if (matches.isEmpty()) {
            System.out.println("  Aucune correspondance trouvée.\n");
            return;
        }

        System.out.printf("  Top %d résultats :%n", TOP_N);
        for (int i = 0; i < matches.size(); i++) {
            FaceRecognizer.Match m = matches.get(i);
            String bar = progressBar(m.score, 20);
            System.out.printf("    %d. %-25s  %s  %.1f%%%n",
                    i + 1,
                    m.person.getFirstName() + " " + m.person.getLastName(),
                    bar,
                    m.score * 100);
        }
        System.out.println();
    }

    // ── Utilitaires d'affichage ───────────────────────────────────────────────

    private static void printBanner() {
        System.out.println();
        System.out.println("=".repeat(60));
        System.out.println("   RECONNAISSANCE FACIALE  —  ACP / Eigenfaces");
        System.out.println("   Projet Data & Traitement d'Images  |  CY Tech");
        System.out.println("=".repeat(60));
        System.out.println();
    }

    private static void section(String title) {
        System.out.println("-".repeat(60));
        System.out.println("  " + title);
        System.out.println("-".repeat(60));
    }

    private static String progressBar(double score, int width) {
        int filled = (int) Math.round(score * width);
        filled = Math.max(0, Math.min(width, filled));
        return "[" + "#".repeat(filled) + ".".repeat(width - filled) + "]";
    }

    // ── Chargement d'une image depuis un fichier ──────────────────────────────

    private static Image loadImage(File f) throws IOException {
        BufferedImage bImg = ImageIO.read(f);
        if (bImg == null) throw new IOException("Format non reconnu : " + f.getName());
        int w = bImg.getWidth(), h = bImg.getHeight();
        double[][] pixels = new double[h][w];
        for (int row = 0; row < h; row++)
            for (int col = 0; col < w; col++)
                pixels[row][col] = bImg.getRGB(col, row);
        return new Image(-1, w, h, pixels);
    }
}
