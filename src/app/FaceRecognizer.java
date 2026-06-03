package app;

import tools.ImageTools;
import tools.MathsTools;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class FaceRecognizer {

    private DataSet  dataset;
    private double   threshold;

    private double[][] trainingProjections;
    private Person[]   trainingLabels;

    // ──────────────────────────────────────────────────────────────
    //  Classe interne : résultat de reconnaissance avec score
    // ──────────────────────────────────────────────────────────────

    public static class Match implements Comparable<Match> {
        public final Person person;
        /** Score de similarité normalisé ∈ [0, 1]  (1 = identique) */
        public final double score;
        /** Distance euclidienne brute dans l'espace eigenfaces */
        public final double distance;

        public Match(Person person, double score, double distance) {
            this.person   = person;
            this.score    = score;
            this.distance = distance;
        }

        @Override
        public int compareTo(Match o) {
            return Double.compare(this.score, o.score);   // ordre naturel croissant
        }

        @Override
        public String toString() {
            return String.format("Match{person=%s %s, score=%.1f%%, dist=%.2f}",
                    person.getFirstName(), person.getLastName(),
                    score * 100, distance);
        }
    }

    // ──────────────────────────────────────────────────────────────
    //  Constructeur
    // ──────────────────────────────────────────────────────────────

    public FaceRecognizer(DataSet dataset, double threshold) {
        this.dataset   = dataset;
        this.threshold = threshold;
    }

    /** Taille cible après resize. 64×64 = 4096 pixels, bon compromis vitesse/précision. */
    private static final int RESIZE_TARGET = 64;

    public double  getThreshold() { return threshold; }
    public DataSet getDataSet()   { return dataset; }

    // ──────────────────────────────────────────────────────────────
    //  Entraînement
    // ──────────────────────────────────────────────────────────────

    public void train() {
        List<Image>  images = dataset.getImages();
        List<Person> people = dataset.getPeople();
        int n = images.size();

        // 1. Resize → niveaux de gris → vectorisation
        double[][] matrix = new double[n][];
        for (int i = 0; i < n; i++) {
            Image resized = ImageTools.resize(images.get(i), RESIZE_TARGET);
            Image gray    = ImageTools.convertGray(resized);
            matrix[i]     = ImageTools.vectorize(gray);
        }

        // 2. Visage moyen
        double[] mean = MathsTools.calculateMeanFace(matrix);
        dataset.setMeanFace(mean);

        // 3. Centrage
        double[][] centered = MathsTools.centerData(matrix, mean);

        // 4. Matrice de covariance réduite M×M
        double[][] cov = MathsTools.calculateCov(centered);

        // 5. Eigenfaces dans l'espace image (K × N²)
        //    On utilise la méthode étendue qui effectue la remontée Xᵀ·v
        double[][] eigenFaces = MathsTools.calculateEigenFacesFromCentered(centered, cov);
        dataset.setEigenFaces(eigenFaces);

        // 6. Projections des images d'entraînement
        trainingProjections = new double[n][];
        trainingLabels      = new Person[n];
        for (int i = 0; i < n; i++) {
            trainingProjections[i] = MathsTools.project(centered[i], eigenFaces);
            // Retrouve la Person dont l'id correspond à l'image
            int imgPersonId = images.get(i).getId();
            trainingLabels[i] = people.stream()
                    .filter(p -> p.getId() == imgPersonId)
                    .findFirst()
                    .orElse(people.get(0));
        }

        System.out.printf("Entraînement terminé : %d images, %d eigenfaces.%n",
                n, eigenFaces.length);
    }

    // ──────────────────────────────────────────────────────────────
    //  Identification (meilleur résultat unique)
    // ──────────────────────────────────────────────────────────────

    /**
     * Retourne la personne la plus probable, ou null si en dessous du seuil.
     */
    public Person identifyPerson(Image img) {
        List<Match> top = getTopMatches(img, 1);
        if (top.isEmpty()) return null;
        Match best = top.get(0);
        return best.distance <= threshold ? best.person : null;
    }

    // ──────────────────────────────────────────────────────────────
    //  Top-N résultats (pour l'UI)
    // ──────────────────────────────────────────────────────────────

    /**
     * Retourne les N meilleures correspondances triées par score décroissant.
     * Le score est normalisé : 1.0 = distance nulle, 0.0 = distance ≥ maxDist.
     *
     * @param img  image à identifier
     * @param topN nombre de résultats souhaités
     * @return liste de Match (taille ≤ topN)
     */
    
    public List<Match> getTopMatches(Image img, int topN) {
        if (trainingProjections == null) {
            throw new IllegalStateException("Le modèle n'a pas été entraîné. Appelez train() d'abord.");
        }

        double[] mean       = dataset.getMeanFace();
        double[][] eigenFaces = dataset.getEigenFaces();

        // Prétraitement de l'image requête : resize → gris → vectorisation
        Image resized = ImageTools.resize(img, RESIZE_TARGET);
        double[] vector   = ImageTools.vectorize(ImageTools.convertGray(resized));
        double[] centered = new double[vector.length];
        for (int i = 0; i < vector.length; i++) centered[i] = vector[i] - mean[i];

        // Projection
        double[] projection = MathsTools.project(centered, eigenFaces);

        // Calcul de toutes les distances
        int n = trainingProjections.length;
        double[] distances = new double[n];
        double minDist = Double.MAX_VALUE;
        double maxDist = 0.0;
        for (int i = 0; i < n; i++) {
            distances[i] = MathsTools.calculateDistance(projection, trainingProjections[i]);
            if (distances[i] < minDist) minDist = distances[i];
            if (distances[i] > maxDist) maxDist = distances[i];
        }

        System.out.printf("  [DEBUG] distances min=%.2f  max=%.2f%n", minDist, maxDist);

        // Score min-max : 1.0 pour le plus proche, 0.0 pour le plus loin
        // Robuste meme quand minDist ~ 0 (image identique dans le dataset)
        double range = maxDist - minDist;
        List<Match> matches = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double score = (range > 1e-9) ? (maxDist - distances[i]) / range : 1.0;
            matches.add(new Match(trainingLabels[i], score, distances[i]));
        }

        // Tri décroissant + dédoublonnage par personne (garde le meilleur score)
        matches.sort(Comparator.reverseOrder());
        List<Match> deduped = new ArrayList<>();
        List<Integer> seen  = new ArrayList<>();
        for (Match m : matches) {
            int id = m.person.getId();
            if (!seen.contains(id)) {
                deduped.add(m);
                seen.add(id);
            }
            if (deduped.size() == topN) break;
        }
        return deduped;
    }
}