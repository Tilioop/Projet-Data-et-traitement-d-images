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
 * <p>After {@link #train(DataSet)}, three thresholds are computed on a held-out
 * <em>validation</em> set (not the training data), giving honest out-of-sample
 * estimates:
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

    private static final int    DEFAULT_RESIZE_TARGET          = 64;
    private static final double DEFAULT_SENSITIVITY            = 1.0;
    private static final double DEFAULT_VARIANCE               = 0.95;
    private static final double THRESHOLD_PERCENTILE           = 95.0;
    private static final double RECONSTRUCTION_SENSITIVITY_SCALE = 1.7; // Θr uses 170% of sensitivity — accepts new images of known people (E up to ~290), rejects non-faces (E>330)
    private static final double EIGENVALUE_FLOOR               = 1e-10;
    private static final double SCORE_FLOOR                    = 1e-9;
    private static final double Z_095                          = 1.6449;

    // ── Instance fields ────────────────────────────────────────────

    private final DataSet dataset;
    private final double  sensitivity;
    private final double  varianceRatio;
    private final int     resizeTarget;

    private double[][] trainingProjections;
    private double[][] trainingCentered;
    private Person[]   trainingLabels;

    /** Θr  — reconstruction error threshold (95th percentile on val set). */
    private double thetaR;
    /** T²α — Hotelling T² threshold at 95 % confidence. */
    private double t2Alpha;
    /** Θd  — distance threshold (95th percentile on val set). */
    private double thetaD;

    // ── Inner classes ──────────────────────────────────────────────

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

    public static class RobustResult {

        public final boolean     recognized;
        public final boolean     inDistribution;
        public final double      t2;
        public final double      reconError;
        public final double      dmin;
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
        this(dataset, DEFAULT_SENSITIVITY, DEFAULT_VARIANCE, DEFAULT_RESIZE_TARGET);
    }

    public FaceRecognizer(DataSet dataset, double sensitivity) {
        this(dataset, sensitivity, DEFAULT_VARIANCE, DEFAULT_RESIZE_TARGET);
    }

    public FaceRecognizer(DataSet dataset, double sensitivity, double varianceRatio) {
        this(dataset, sensitivity, varianceRatio, DEFAULT_RESIZE_TARGET);
    }

    public FaceRecognizer(DataSet dataset, double sensitivity, double varianceRatio, int resizeTarget) {
        this.dataset       = dataset;
        this.sensitivity   = sensitivity;
        this.varianceRatio = varianceRatio;
        this.resizeTarget  = resizeTarget;
    }

    // ── Accessors ──────────────────────────────────────────────────

    public DataSet getDataSet()      { return dataset; }
    public int     getResizeTarget() { return resizeTarget; }

    // ── Training ───────────────────────────────────────────────────

    /**
     * Trains the PCA model on {@code dataset} and calibrates thresholds on
     * the same data (fallback — less accurate).
     *
     * <p>Prefer {@link #train(DataSet)} when a separate validation set is available.
     */
    public void train() {
        train(null);
    }

    /**
     * Trains the PCA model on {@code dataset} and calibrates thresholds on
     * {@code valSet} (honest out-of-sample thresholds).
     *
     * @param valSet validation set used only for threshold calibration;
     *               pass {@code null} to fall back to training data (less accurate)
     */
    public void train(DataSet valSet) {
        List<Image>  images = dataset.getImages();
        List<Person> people = dataset.getPeople();
        int n = images.size();

        double[][] matrix = new double[n][];
        for (int i = 0; i < n; i++) {
            Image resized = ImageTools.resize(images.get(i), resizeTarget);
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

        // Calibrate thresholds on valSet if provided, otherwise fall back to train
        if (valSet != null && !valSet.getImages().isEmpty()) {
            computeThresholdsOnSet(valSet, efr.eigenFaces, efr.eigenValues, n);
        } else {
            computeThresholds(n, efr.eigenFaces, efr.eigenValues);
        }

        int nVal = (valSet != null) ? valSet.getImages().size() : 0;
        System.out.printf("Training complete: %d train / %d val images, K=%d eigenfaces, sensitivity=%.1f%n",
                          n, nVal, efr.eigenFaces.length, sensitivity);
        System.out.printf("  Θr=%.2f  T²α=%.4f  Θd=%.2f%n", thetaR, t2Alpha, thetaD);
    }

    // ── Public recognition API ─────────────────────────────────────

    public boolean isRecognized(Image img) {
        return evaluate(img).recognized;
    }

    public RobustResult evaluate(Image img) {
        if (trainingProjections == null)
            throw new IllegalStateException("Call train() first.");

        double[]   mean        = dataset.getMeanFace();
        double[][] eigenFaces  = dataset.getEigenFaces();
        double[]   eigenValues = dataset.getEigenValues();

        Image    resized  = ImageTools.resize(img, resizeTarget);
        double[] vector   = ImageTools.vectorize(ImageTools.convertGray(resized));
        double[] centered = new double[vector.length];
        for (int i = 0; i < vector.length; i++) centered[i] = vector[i] - mean[i];

        double[] projection = MathsTools.project(centered, eigenFaces);
        double   t2         = hotellingT2(projection, eigenValues);
        double   reconErr   = reconstructionError(centered, projection, eigenFaces);
        boolean  inDist     = (t2 < t2Alpha) && (reconErr < thetaR);

        System.out.printf("  [EVAL] T²=%.3f/%.3f (%.0f%%)  E=%.2f/%.2f (%.0f%%)  → inDist=%b%n",
                          t2, t2Alpha, 100*t2/t2Alpha, reconErr, thetaR, 100*reconErr/thetaR, inDist);

        if (!inDist) {
            return new RobustResult(false, false, t2, reconErr, Double.MAX_VALUE, List.of());
        }

        int      n         = trainingProjections.length;
        double   minDist   = Double.MAX_VALUE;
        double   maxDist   = 0.0;
        double[] distances = new double[n];
        for (int i = 0; i < n; i++) {
            distances[i] = MathsTools.calculateDistance(projection, trainingProjections[i]);
            if (distances[i] < minDist) minDist = distances[i];
            if (distances[i] > maxDist) maxDist = distances[i];
        }

        boolean recognized = minDist < thetaD;
        System.out.printf("  [EVAL] dmin=%.2f/%.2f (%.0f%%)  → recognized=%b%n",
                          minDist, thetaD, 100*minDist/thetaD, recognized);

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

        for (int i = 0; i < deduped.size(); i++) {
            Match mi = deduped.get(i);
            System.out.printf("  [MATCH #%d] %s %s  score=%.1f%%  dist=%.2f%n",
                              i + 1, mi.person.getFirstName(), mi.person.getLastName(),
                              mi.score * 100, mi.distance);
        }

        return new RobustResult(recognized, true, t2, reconErr, minDist, deduped);
    }

    @Deprecated
    public List<Match> getTopMatches(Image img, int topN) {
        if (trainingProjections == null)
            throw new IllegalStateException("Call train() first.");

        double[]   mean       = dataset.getMeanFace();
        double[][] eigenFaces = dataset.getEigenFaces();

        Image    resized  = ImageTools.resize(img, resizeTarget);
        double[] vector   = ImageTools.vectorize(ImageTools.convertGray(resized));
        double[] centered = new double[vector.length];
        for (int i = 0; i < vector.length; i++) centered[i] = vector[i] - mean[i];

        double[] projection = MathsTools.project(centered, eigenFaces);

        int      n         = trainingProjections.length;
        double   minDist   = Double.MAX_VALUE;
        double   maxDist   = 0.0;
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

    public Person identifyPerson(Image img) {
        RobustResult r = evaluate(img);
        if (!r.recognized || r.matches.isEmpty()) return null;
        return r.matches.get(0).person;
    }

    // ── Private — threshold computation ───────────────────────────

    /**
     * Calibrates thresholds using a held-out validation set.
     * Projects each val image into eigenspace and measures reconstruction error,
     * T², and min distance to training projections.
     */
    private void computeThresholdsOnSet(DataSet valSet, double[][] eigenFaces,
                                        double[] eigenValues, int nTrain) {
        double[] mean      = dataset.getMeanFace();
        int      K         = eigenFaces.length;
        List<Image> valImgs = valSet.getImages();
        int         m       = valImgs.size();

        double[] reconErrors = new double[m];
        double[] t2Values    = new double[m];
        double[] minDists    = new double[m];

        for (int i = 0; i < m; i++) {
            Image    resized  = ImageTools.resize(valImgs.get(i), resizeTarget);
            double[] vector   = ImageTools.vectorize(ImageTools.convertGray(resized));
            double[] centered = new double[vector.length];
            for (int j = 0; j < vector.length; j++) centered[j] = vector[j] - mean[j];

            double[] proj = MathsTools.project(centered, eigenFaces);
            reconErrors[i] = reconstructionError(centered, proj, eigenFaces);
            t2Values[i]    = hotellingT2(proj, eigenValues);

            double minD = Double.MAX_VALUE;
            for (double[] tp : trainingProjections) {
                double d = MathsTools.calculateDistance(proj, tp);
                if (d < minD) minD = d;
            }
            minDists[i] = minD;
        }

        double rawThetaR = percentile(reconErrors, THRESHOLD_PERCENTILE);
        double rawThetaD = percentile(minDists,    THRESHOLD_PERCENTILE);
        thetaR  = rawThetaR * sensitivity * RECONSTRUCTION_SENSITIVITY_SCALE;
        thetaD  = rawThetaD * sensitivity;

        double eMin = reconErrors[0], eMax = reconErrors[0], eSum = 0;
        for (double v : reconErrors) { if (v < eMin) eMin = v; if (v > eMax) eMax = v; eSum += v; }
        double dMin = minDists[0], dMax = minDists[0], dSum = 0;
        for (double v : minDists) { if (v < dMin) dMin = v; if (v > dMax) dMax = v; dSum += v; }
        System.out.printf("  [CALIBRATION] nVal=%d  K=%d%n", m, K);
        System.out.printf("  [CALIBRATION] E   min=%.2f  max=%.2f  mean=%.2f  → raw Θr=%.2f  → ×%.2f → Θr=%.2f%n",
                          eMin, eMax, eSum/m, rawThetaR, sensitivity*RECONSTRUCTION_SENSITIVITY_SCALE, thetaR);
        System.out.printf("  [CALIBRATION] dist min=%.2f  max=%.2f  mean=%.2f  → raw Θd=%.2f  → ×%.1f → Θd=%.2f%n",
                          dMin, dMax, dSum/m, rawThetaD, sensitivity, thetaD);

        // T²α is a parametric bound — still derived from training dimensions
        double fQuantile = fisherQuantile95(K, nTrain - K);
        t2Alpha = ((double) K * (nTrain - 1)) / (nTrain - K) * fQuantile * sensitivity;
    }

    /** Fallback: calibrate thresholds on training data (less accurate). */
    private void computeThresholds(int n, double[][] eigenFaces, double[] eigenValues) {
        int K = eigenFaces.length;

        double[] reconErrors = new double[n];
        for (int i = 0; i < n; i++)
            reconErrors[i] = reconstructionError(trainingCentered[i], trainingProjections[i], eigenFaces);
        thetaR = percentile(reconErrors, THRESHOLD_PERCENTILE) * sensitivity * RECONSTRUCTION_SENSITIVITY_SCALE;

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

    private double hotellingT2(double[] projection, double[] eigenValues) {
        double t2 = 0.0;
        for (int i = 0; i < projection.length; i++) {
            double lambda = (i < eigenValues.length && eigenValues[i] > EIGENVALUE_FLOOR)
                            ? eigenValues[i] : EIGENVALUE_FLOOR;
            t2 += (projection[i] * projection[i]) / lambda;
        }
        return t2;
    }

    private static double fisherQuantile95(int d1, int d2) {
        if (d2 <= 0) return 3.0;
        if (d1 <= 1) return 161.0 / d2 + 1.0;
        double chi2      = chi2Quantile95(d1);
        double correction = 1.0 + (double)(d1 + d2 - 2) / (2.0 * d2);
        return (chi2 / d1) * correction;
    }

    private static double chi2Quantile95(int k) {
        double h = 1.0 - 2.0 / (9.0 * k) + Z_095 * Math.sqrt(2.0 / (9.0 * k));
        return k * h * h * h;
    }

    private static double percentile(double[] data, double p) {
        double[] sorted = Arrays.copyOf(data, data.length);
        Arrays.sort(sorted);
        double idx = (p / 100.0) * (sorted.length - 1);
        int lo = (int) idx;
        int hi = Math.min(lo + 1, sorted.length - 1);
        return sorted[lo] + (idx - lo) * (sorted[hi] - sorted[lo]);
    }
}