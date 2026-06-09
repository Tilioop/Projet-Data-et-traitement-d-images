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
 * <p>Recognition decision:
 * <pre>
 *   if T²_new &lt; T²α  AND  E(J_new) &lt; Θr   →  face is in-distribution
 *       if dmin &lt; Θd  →  person identified
 *       else          →  unknown person
 *   else              →  atypical / unknown face
 * </pre>
 */
public class FaceRecognizer {

    // ── Constants ──────────────────────────────────────────────────

    private static final int    RESIZE_TARGET        = 64;
    private static final double DEFAULT_SENSITIVITY  = 2.0;
    private static final double DEFAULT_VARIANCE     = 0.95;
    private static final double THRESHOLD_PERCENTILE = 95.0;
    private static final double EIGENVALUE_FLOOR     = 1e-10;
    private static final double SCORE_FLOOR          = 1e-9;
    private static final double Z_095               = 1.6449;

    // ── Instance fields ────────────────────────────────────────────

    private final DataSet dataset;
    private final double  sensitivity;
    private final double  varianceRatio;

    private double[][] trainingProjections;
    private double[][] trainingCentered;
    private Person[]   trainingLabels;

    /** Θr  — reconstruction error threshold (95th percentile). */
    private double thetaR;
    /** T²α — Hotelling T² threshold at 95 % confidence. */
    private double t2Alpha;
    /** Θd  — distance threshold (95th percentile of training min-distances). */
    private double thetaD;

    // ── Inner classes ──────────────────────────────────────────────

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

        @Override
        public int compareTo(Match o) { return Double.compare(this.score, o.score); }

        @Override
        public String toString() {
            return String.format("Match{person=%s %s, score=%.1f%%, dist=%.2f}",
                    person.getFirstName(), person.getLastName(), score * 100, distance);
        }
    }

    /**
     * Full evaluation result for a query image, including diagnostics.
     */
    public static class RobustResult {

        /** Whether the face passed all three tests and was matched to a known person. */
        public final boolean     recognized;
        /** Whether the face passed the T² and reconstruction tests (in-distribution). */
        public final boolean     inDistribution;
        public final double      t2;
        public final double      reconError;
        public final double      dmin;
        /** Top-3 matches; empty if not in-distribution. */
        public final List<Match> matches;

        RobustResult(boolean recognized, boolean inDistribution,
                     double t2, double reconError, double dmin, List<Match> matches) {
            this.recognized     = recognized;
            this.inDistribution = inDistribution;
            this.t2             = t2;
            this.reconError     = reconError;
            this.dmin           = dmin;
            this.matches        = matches;
        }
    }

    // ── Constructors ───────────────────────────────────────────────

    public FaceRecognizer(DataSet dataset) {
        this(dataset, DEFAULT_SENSITIVITY, DEFAULT_VARIANCE);
    }

    /**
     * @param sensitivity   threshold multiplier — 1.0 = strict, 2.0 = recommended, 3.0+ = permissive
     * @param varianceRatio fraction of variance to retain for K selection, e.g. 0.95
     */
    public FaceRecognizer(DataSet dataset, double sensitivity, double varianceRatio) {
        this.dataset       = dataset;
        this.sensitivity   = sensitivity;
        this.varianceRatio = varianceRatio;
    }

    /** Overload with default variance ratio ({@value #DEFAULT_VARIANCE}). */
    public FaceRecognizer(DataSet dataset, double sensitivity) {
        this(dataset, sensitivity, DEFAULT_VARIANCE);
    }

    // ── Accessor ───────────────────────────────────────────────────

    public DataSet getDataSet() { return dataset; }

    // ── Training ───────────────────────────────────────────────────

    /**
     * Trains the PCA model on the current dataset and computes automatic thresholds.
     */
    public void train() {
        List<Image>  images = dataset.getImages();
        List<Person> people = dataset.getPeople();
        int n = images.size();

        double[][] matrix = new double[n][];
        for (int i = 0; i < n; i++) {
            Image resized = ImageTools.resize(images.get(i), RESIZE_TARGET);
            matrix[i]    = ImageTools.vectorize(ImageTools.convertGray(resized));
        }

        double[] mean = MathsTools.calculateMeanFace(matrix);
        dataset.setMeanFace(mean);

        double[][] centered = MathsTools.centerData(matrix, mean);
        double[][] cov      = MathsTools.calculateCov(centered);

        EigenFacesResult efr = MathsTools.calculateEigenFacesWithValues(centered, cov, varianceRatio);
        dataset.setEigenFaces(efr.eigenFaces);
        dataset.setEigenValues(efr.eigenValues);

        trainingProjections = new double[n][];
        trainingLabels      = new Person[n];
        trainingCentered    = centered;
        for (int i = 0; i < n; i++) {
            trainingProjections[i] = MathsTools.project(centered[i], efr.eigenFaces);
            int pid = images.get(i).getId();
            trainingLabels[i] = people.stream()
                .filter(p -> p.getId() == pid).findFirst().orElse(people.get(0));
        }

        computeThresholds(n, efr.eigenFaces, efr.eigenValues);

        System.out.printf("Training complete: %d images, K=%d eigenfaces.%n", n, efr.eigenFaces.length);
        System.out.printf("  Θr=%.2f  T²α=%.4f  Θd=%.2f%n", thetaR, t2Alpha, thetaD);
    }

    // ── Public recognition API ─────────────────────────────────────

    /**
     * Returns {@code true} if the face passes all three robust tests.
     *
     * @param img query image
     * @return {@code true} if the face is recognised
     */
    public boolean isRecognized(Image img) {
        return evaluate(img).recognized;
    }

    /**
     * Runs the full 3-stage pipeline and returns detailed diagnostics.
     *
     * @param img query image
     * @return {@link RobustResult} with scores, distances and top-3 matches
     * @throws IllegalStateException if {@link #train()} has not been called
     */
    public RobustResult evaluate(Image img) {
        if (trainingProjections == null)
            throw new IllegalStateException("Call train() first.");

        double[]   mean       = dataset.getMeanFace();
        double[][] eigenFaces = dataset.getEigenFaces();
        double[]   eigenValues = dataset.getEigenValues();

        Image    resized    = ImageTools.resize(img, RESIZE_TARGET);
        double[] vector     = ImageTools.vectorize(ImageTools.convertGray(resized));
        double[] centered   = new double[vector.length];
        for (int i = 0; i < vector.length; i++) centered[i] = vector[i] - mean[i];

        double[] projection = MathsTools.project(centered, eigenFaces);
        double   t2         = hotellingT2(projection, eigenValues);
        double   reconErr   = reconstructionError(centered, projection, eigenFaces);
        boolean  inDist     = (t2 < t2Alpha) && (reconErr < thetaR);

        System.out.printf("  [ROBUST] T²=%.4f/%.4f  E=%.2f/%.2f  inDist=%b%n",
                          t2, t2Alpha, reconErr, thetaR, inDist);

        if (!inDist) {
            return new RobustResult(false, false, t2, reconErr, Double.MAX_VALUE, List.of());
        }

        int      n       = trainingProjections.length;
        double   minDist = Double.MAX_VALUE;
        double   maxDist = 0.0;
        double[] distances = new double[n];
        for (int i = 0; i < n; i++) {
            distances[i] = MathsTools.calculateDistance(projection, trainingProjections[i]);
            if (distances[i] < minDist) minDist = distances[i];
            if (distances[i] > maxDist) maxDist = distances[i];
        }

        System.out.printf("  [ROBUST] dmin=%.2f/%.2f%n", minDist, thetaD);

        boolean recognized = minDist < thetaD;

        List<Match> matches = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double score = (maxDist > SCORE_FLOOR) ? (maxDist - distances[i]) / maxDist : 1.0;
            matches.add(new Match(trainingLabels[i], score, distances[i]));
        }
        matches.sort(Comparator.reverseOrder());

        List<Match>   deduped = new ArrayList<>();
        List<Integer> seen    = new ArrayList<>();
        for (Match m : matches) {
            int id = m.person.getId();
            if (!seen.contains(id)) { deduped.add(m); seen.add(id); }
            if (deduped.size() == 3) break;
        }

        return new RobustResult(recognized, true, t2, reconErr, minDist, deduped);
    }

    /**
     * Returns the top-N matches for a query image without the robust gating logic.
     *
     * @deprecated Prefer {@link #evaluate(Image)} for robust results.
     */
    @Deprecated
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

        int      n        = trainingProjections.length;
        double   minDist  = Double.MAX_VALUE;
        double   maxDist  = 0.0;
        double[] distances = new double[n];
        for (int i = 0; i < n; i++) {
            distances[i] = MathsTools.calculateDistance(projection, trainingProjections[i]);
            if (distances[i] < minDist) minDist = distances[i];
            if (distances[i] > maxDist) maxDist = distances[i];
        }

        List<Match> matches = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double score = (maxDist > SCORE_FLOOR) ? (maxDist - distances[i]) / maxDist : 1.0;
            matches.add(new Match(trainingLabels[i], score, distances[i]));
        }
        matches.sort(Comparator.reverseOrder());

        List<Match>   deduped = new ArrayList<>();
        List<Integer> seen    = new ArrayList<>();
        for (Match m : matches) {
            int id = m.person.getId();
            if (!seen.contains(id)) { deduped.add(m); seen.add(id); }
            if (deduped.size() == topN) break;
        }
        return deduped;
    }

    /**
     * Returns the best-matching person, or {@code null} if the face is not recognised.
     *
     * @param img query image
     * @return identified {@link Person} or {@code null}
     */
    public Person identifyPerson(Image img) {
        RobustResult r = evaluate(img);
        if (!r.recognized || r.matches.isEmpty()) return null;
        return r.matches.get(0).person;
    }

    // ── Private — threshold computation ───────────────────────────

    private void computeThresholds(int n, double[][] eigenFaces, double[] eigenValues) {
        int K = eigenFaces.length;

        double[] reconErrors = new double[n];
        for (int i = 0; i < n; i++)
            reconErrors[i] = reconstructionError(trainingCentered[i], trainingProjections[i], eigenFaces);
        thetaR = percentile(reconErrors, THRESHOLD_PERCENTILE) * sensitivity;

        double fQuantile = fisherQuantile95(K, n - K);
        t2Alpha = ((double) K * (n - 1)) / (n - K) * fQuantile * sensitivity;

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
        thetaD = percentile(minDists, THRESHOLD_PERCENTILE) * sensitivity;
    }

    // ── Private — statistical helpers ─────────────────────────────

    /**
     * L2 reconstruction error ‖centered − Σ β_i · ε_i‖₂.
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

    /**
     * Hotelling T² statistic for a query projection given eigenvalues λ_i.
     */
    private double hotellingT2(double[] projection, double[] eigenValues) {
        double t2 = 0.0;
        for (int i = 0; i < projection.length; i++) {
            double lambda = (i < eigenValues.length && eigenValues[i] > EIGENVALUE_FLOOR)
                            ? eigenValues[i] : EIGENVALUE_FLOOR;
            t2 += (projection[i] * projection[i]) / lambda;
        }
        return t2;
    }

    /**
     * Approximation of the F(d1, d2) 95th-percentile quantile via
     * Wilson-Hilferty chi² correction.
     */
    private static double fisherQuantile95(int d1, int d2) {
        if (d2 <= 0) return 3.0;
        if (d1 <= 1) return 161.0 / d2 + 1.0;
        double chi2      = chi2Quantile95(d1);
        double correction = 1.0 + (double)(d1 + d2 - 2) / (2.0 * d2);
        return (chi2 / d1) * correction;
    }

    /**
     * Chi² 95th-percentile via Wilson-Hilferty approximation.
     */
    private static double chi2Quantile95(int k) {
        double h = 1.0 - 2.0 / (9.0 * k) + Z_095 * Math.sqrt(2.0 / (9.0 * k));
        return k * h * h * h;
    }

    /**
     * p-th percentile of a double array using linear interpolation.
     */
    private static double percentile(double[] data, double p) {
        double[] sorted = Arrays.copyOf(data, data.length);
        Arrays.sort(sorted);
        double idx = (p / 100.0) * (sorted.length - 1);
        int lo = (int) idx;
        int hi = Math.min(lo + 1, sorted.length - 1);
        return sorted[lo] + (idx - lo) * (sorted[hi] - sorted[lo]);
    }
}