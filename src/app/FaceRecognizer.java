package app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import tools.ImageTools;
import tools.MathsTools;
import tools.MathsTools.EigenFacesResult;

/**
 * PCA-based face recognition engine with automatic robust thresholds.
 *
 * <p>After {@link #train()}, three thresholds are computed automatically on the
 * training set itself (no manual tuning required):
 * <ol>
 *   <li><b>Θr</b> — 95th-percentile reconstruction error.</li>
 *   <li><b>T²α</b> — Hotelling T² threshold at 95 % confidence (Fisher quantile).</li>
 *   <li><b>Θd</b> — 95th-percentile of minimum distances among known faces.</li>
 * </ol>
 *
 * <p>Recognition decision (§3.4 robustness):
 * <pre>
 *   if T²_new &lt; T²α  AND  E(J_new) &lt; Θr   →  face is in-distribution
 *       if dmin &lt; Θd  →  person identified
 *       else          →  unknown person
 *   else              →  atypical / unknown face
 * </pre>
 */
public class FaceRecognizer {

    private DataSet dataset;
    private double[][] trainingProjections;
    private double[][] trainingCentered;   // kept for reconstruction error
    private Person[]   trainingLabels;

    // ── Auto-computed thresholds (set after train()) ───────────────
    private double thetaR;   // reconstruction error threshold (95th pct)
    private double t2Alpha;  // Hotelling T² threshold
    private double thetaD;   // distance threshold (95th pct of training min-dists)
    private final double sensitivity;  // multiplicateur sur les seuils
    private final double varianceRatio; // fraction de variance retenue (ex: 0.95)

    /**
     * A single recognition result pairing a candidate {@link Person} with a
     * similarity score and the raw eigenface-space distance.
     */
    public static class Match implements Comparable<Match> {

        public final Person person;
        public final double score;
        public final double distance;

        public Match(Person person, double score, double distance) {
            this.person   = person;
            this.score    = score;
            this.distance = distance;
        }

        @Override public int compareTo(Match o) { return Double.compare(this.score, o.score); }

        @Override
        public String toString() {
            return String.format("Match{person=%s %s, score=%.1f%%, dist=%.2f}",
                    person.getFirstName(), person.getLastName(), score * 100, distance);
        }
    }

    public FaceRecognizer(DataSet dataset) {
        this(dataset, 2.0, 0.95);
    }

    /**
     * @param sensitivity  Multiplicateur sur les 3 seuils. 1.0=strict, 2.0=recommandé, 3.0+=permissif.
     * @param varianceRatio Fraction de variance à retenir pour le choix de K. Ex: 0.95, 0.99.
     */
    public FaceRecognizer(DataSet dataset, double sensitivity, double varianceRatio) {
        this.dataset       = dataset;
        this.sensitivity   = sensitivity;
        this.varianceRatio = varianceRatio;
    }

    /** Overload sans varianceRatio (défaut 0.95). */
    public FaceRecognizer(DataSet dataset, double sensitivity) {
        this(dataset, sensitivity, 0.95);
    }

    private static final int RESIZE_TARGET = 64;

    public DataSet getDataSet() { return dataset; }

    // ── Training ───────────────────────────────────────────────────

    public void train() {
        List<Image>  images = dataset.getImages();
        List<Person> people = dataset.getPeople();
        int n = images.size();

        // 1. Resize → grayscale → flatten
        double[][] matrix = new double[n][];
        for (int i = 0; i < n; i++) {
            Image resized = ImageTools.resize(images.get(i), RESIZE_TARGET);
            matrix[i]     = ImageTools.vectorize(ImageTools.convertGray(resized));
        }

        // 2. Mean face
        double[] mean = MathsTools.calculateMeanFace(matrix);
        dataset.setMeanFace(mean);

        // 3. Centre
        double[][] centered = MathsTools.centerData(matrix, mean);

        // 4. Covariance + eigenfaces + eigenvalues
        double[][] cov = MathsTools.calculateCov(centered);
        EigenFacesResult efr = MathsTools.calculateEigenFacesWithValues(centered, cov, varianceRatio);
        dataset.setEigenFaces(efr.eigenFaces);
        dataset.setEigenValues(efr.eigenValues);

        // 5. Project training images
        trainingProjections = new double[n][];
        trainingLabels      = new Person[n];
        trainingCentered    = centered;
        for (int i = 0; i < n; i++) {
            trainingProjections[i] = MathsTools.project(centered[i], efr.eigenFaces);
            int pid = images.get(i).getId();
            trainingLabels[i] = people.stream()
                .filter(p -> p.getId() == pid).findFirst().orElse(people.get(0));
        }

        // 6. Compute automatic thresholds
        computeThresholds(n, efr.eigenFaces, efr.eigenValues);

        System.out.printf("Training complete: %d images, K=%d eigenfaces.%n", n, efr.eigenFaces.length);
        System.out.printf("  Θr=%.2f  T²α=%.4f  Θd=%.2f%n", thetaR, t2Alpha, thetaD);
    }

    // ── Threshold computation ──────────────────────────────────────

    private void computeThresholds(int n, double[][] eigenFaces, double[] eigenValues) {
        int K = eigenFaces.length;

        // ── Θr : 95th percentile of reconstruction errors on training set ──
        double[] reconErrors = new double[n];
        for (int i = 0; i < n; i++) {
            reconErrors[i] = reconstructionError(trainingCentered[i], trainingProjections[i], eigenFaces);
        }
        thetaR  = percentile(reconErrors, 95.0) * sensitivity;

        // ── T²α : Hotelling threshold at 95% confidence ──────────────────
        // F quantile approximation for F(K, n-K) at 95%: use simple formula
        // T²α = K(n-1)/(n-K) * F_quantile
        // F_quantile(K, n-K, 0.95) approximated by chi2(K,0.95)/K  when n large
        // For robustness we use a conservative chi2 approximation
        double fQuantile = fisherQuantile95(K, n - K);
        t2Alpha = ((double) K * (n - 1)) / (n - K) * fQuantile * sensitivity;

        // ── Θd : 95th percentile of per-training-image min-distances ──────
        double[] minDists = new double[n];
        for (int i = 0; i < n; i++) {
            double minD = Double.MAX_VALUE;
            for (int j = 0; j < n; j++) {
                if (i == j) continue;
                double d = MathsTools.calculateDistance(trainingProjections[i], trainingProjections[j]);
                if (d < minD) minD = d;
            }
            minDists[i] = minD;
        }
        thetaD = percentile(minDists, 95.0) * sensitivity;
    }

    /**
     * Reconstruction error ‖centered - projection_reconstructed‖² (L2 squared).
     * projection_reconstructed = Σ β_i · ε_i  (sum in image space).
     */
    private double reconstructionError(double[] centered, double[] projection, double[][] eigenFaces) {
        int N2 = centered.length;
        int K  = eigenFaces.length;
        double[] reconstructed = new double[N2];
        for (int i = 0; i < K; i++)
            for (int j = 0; j < N2; j++)
                reconstructed[j] += projection[i] * eigenFaces[i][j];
        double err = 0.0;
        for (int j = 0; j < N2; j++) {
            double d = centered[j] - reconstructed[j];
            err += d * d;
        }
        return Math.sqrt(err);
    }

    /** Hotelling T² for a query projection given eigenvalues λ_i. */
    private double hotellingT2(double[] projection, double[] eigenValues) {
        double t2 = 0.0;
        for (int i = 0; i < projection.length; i++) {
            double lambda = (i < eigenValues.length && eigenValues[i] > 1e-10)
                            ? eigenValues[i] : 1e-10;
            t2 += (projection[i] * projection[i]) / lambda;
        }
        return t2;
    }

    /**
     * Approximation of the F(K, d2) 95th-percentile quantile.
     * Uses Wilson-Hilferty chi² → F approximation for small K,
     * falling back to chi²(K)/K for large samples.
     */
    private static double fisherQuantile95(int d1, int d2) {
        if (d2 <= 0) return 3.0;
        // Simple lookup for common small d1 values (exact from F-tables)
        if (d1 <= 1)  return 161.0 / d2 + 1.0; // rough
        // Wilson-Hilferty chi² approximation: chi²(d1, 0.95) / d1
        double chi2 = chi2Quantile95(d1);
        // F ≈ chi²/d1  when d2 is large; correction factor for small d2
        double correction = 1.0 + (double)(d1 + d2 - 2) / (2.0 * d2);
        return (chi2 / d1) * correction;
    }

    /** Chi² 95th-percentile via Wilson-Hilferty approximation. */
    private static double chi2Quantile95(int k) {
        // z_0.95 = 1.6449
        double z = 1.6449;
        double h = 1.0 - 2.0 / (9.0 * k) + z * Math.sqrt(2.0 / (9.0 * k));
        return k * h * h * h;
    }

    /** p-th percentile of a double array (linear interpolation). */
    private static double percentile(double[] data, double p) {
        double[] sorted = Arrays.copyOf(data, data.length);
        Arrays.sort(sorted);
        double idx = (p / 100.0) * (sorted.length - 1);
        int lo = (int) idx;
        int hi = Math.min(lo + 1, sorted.length - 1);
        return sorted[lo] + (idx - lo) * (sorted[hi] - sorted[lo]);
    }

    // ── Public recognition API ─────────────────────────────────────

    /**
     * 3-stage robust decision (§3.4).
     * Returns {@code true} if the face passes both coherence tests AND dmin < Θd.
     */
    public boolean isRecognized(Image img) {
        RobustResult r = evaluate(img);
        return r.recognized;
    }

    /**
     * Full evaluation result for a query image.
     */
    public static class RobustResult {
        public final boolean recognized;
        public final boolean inDistribution; // passed T² AND reconstruction tests
        public final double  t2;
        public final double  reconError;
        public final double  dmin;
        public final List<Match> matches;    // top-3, empty if not in-distribution

        RobustResult(boolean recognized, boolean inDist,
                     double t2, double reconError, double dmin, List<Match> matches) {
            this.recognized    = recognized;
            this.inDistribution = inDist;
            this.t2            = t2;
            this.reconError    = reconError;
            this.dmin          = dmin;
            this.matches       = matches;
        }
    }

    /**
     * Runs the full 3-stage pipeline and returns detailed diagnostics.
     */
    public RobustResult evaluate(Image img) {
        if (trainingProjections == null)
            throw new IllegalStateException("Call train() first.");

        double[]   mean       = dataset.getMeanFace();
        double[][] eigenFaces = dataset.getEigenFaces();
        double[]   eigenValues = dataset.getEigenValues();

        // Pre-process
        Image    resized  = ImageTools.resize(img, RESIZE_TARGET);
        double[] vector   = ImageTools.vectorize(ImageTools.convertGray(resized));
        double[] centered = new double[vector.length];
        for (int i = 0; i < vector.length; i++) centered[i] = vector[i] - mean[i];

        double[] projection = MathsTools.project(centered, eigenFaces);

        // Test 1 : Hotelling T²
        double t2 = hotellingT2(projection, eigenValues);

        // Test 2 : Reconstruction error
        double reconErr = reconstructionError(centered, projection, eigenFaces);

        boolean inDist = (t2 < t2Alpha) && (reconErr < thetaR);

        System.out.printf("  [ROBUST] T²=%.4f/%.4f  E=%.2f/%.2f  inDist=%b%n",
                          t2, t2Alpha, reconErr, thetaR, inDist);

        if (!inDist) {
            return new RobustResult(false, false, t2, reconErr, Double.MAX_VALUE, List.of());
        }

        // Test 3 : dmin
        int n = trainingProjections.length;
        double minDist = Double.MAX_VALUE;
        double maxDist = 0.0;
        double[] distances = new double[n];
        for (int i = 0; i < n; i++) {
            distances[i] = MathsTools.calculateDistance(projection, trainingProjections[i]);
            if (distances[i] < minDist) minDist = distances[i];
            if (distances[i] > maxDist) maxDist = distances[i];
        }

        System.out.printf("  [ROBUST] dmin=%.2f/%.2f%n", minDist, thetaD);

        boolean recognized = minDist < thetaD;

        // Score : 1.0 = distance nulle, 0.0 = distance égale à maxDist
        // On normalise sur [0, maxDist] et non sur [minDist, maxDist]
        // → le meilleur match n'est plus mécaniquement à 100%
        List<Match> matches = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double score = (maxDist > 1e-9) ? (maxDist - distances[i]) / maxDist : 1.0;
            matches.add(new Match(trainingLabels[i], score, distances[i]));
        }
        matches.sort(Comparator.reverseOrder());
        List<Match> deduped = new ArrayList<>();
        List<Integer> seen  = new ArrayList<>();
        for (Match m : matches) {
            int id = m.person.getId();
            if (!seen.contains(id)) { deduped.add(m); seen.add(id); }
            if (deduped.size() == 3) break;
        }

        return new RobustResult(recognized, true, t2, reconErr, minDist, deduped);
    }

    /** Legacy method — use {@link #evaluate(Image)} instead. */
    public List<Match> getTopMatches(Image img, int topN) {
        if (trainingProjections == null)
            throw new IllegalStateException("Call train() first.");

        double[]   mean       = dataset.getMeanFace();
        double[][] eigenFaces = dataset.getEigenFaces();

        Image    resized  = ImageTools.resize(img, RESIZE_TARGET);
        double[] vector   = ImageTools.vectorize(ImageTools.convertGray(resized));
        double[] centered = new double[vector.length];
        for (int i = 0; i < vector.length; i++) centered[i] = vector[i] - mean[i];

        double[] projection = MathsTools.project(centered, eigenFaces);

        int      n = trainingProjections.length;
        double[] distances = new double[n];
        double   minDist   = Double.MAX_VALUE, maxDist = 0.0;
        for (int i = 0; i < n; i++) {
            distances[i] = MathsTools.calculateDistance(projection, trainingProjections[i]);
            if (distances[i] < minDist) minDist = distances[i];
            if (distances[i] > maxDist) maxDist = distances[i];
        }

        double range = maxDist - minDist;
        List<Match> matches = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double score = (maxDist > 1e-9) ? (maxDist - distances[i]) / maxDist : 1.0;
            matches.add(new Match(trainingLabels[i], score, distances[i]));
        }
        matches.sort(Comparator.reverseOrder());
        List<Match> deduped = new ArrayList<>();
        List<Integer> seen  = new ArrayList<>();
        for (Match m : matches) {
            int id = m.person.getId();
            if (!seen.contains(id)) { deduped.add(m); seen.add(id); }
            if (deduped.size() == topN) break;
        }
        return deduped;
    }

    public Person identifyPerson(Image img) {
        RobustResult r = evaluate(img);
        if (!r.recognized || r.matches.isEmpty()) return null;
        return r.matches.get(0).person;
    }
}