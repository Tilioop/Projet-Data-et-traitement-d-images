package tools;

import java.util.Arrays;
import java.util.Random;

/**
 * Stateless mathematical utility class implementing the linear-algebra
 * operations required by the Eigenfaces PCA pipeline.
 *
 * <p>Typical call order in {@link app.FaceRecognizer#train()}:
 * <ol>
 *   <li>{@link #calculateMeanFace} — compute the average image vector.</li>
 *   <li>{@link #centerData} — subtract the mean from every image vector.</li>
 *   <li>{@link #calculateCov} — build the compact M×M surrogate covariance matrix.</li>
 *   <li>{@link #calculateEigenFacesFromCentered} — extract the K dominant eigenfaces
 *       in full image space via the surrogate trick.</li>
 *   <li>{@link #project} — project any centred image vector onto the eigenface subspace.</li>
 *   <li>{@link #calculateDistance} — measure similarity between two projections.</li>
 * </ol>
 *
 * <p>This class is not meant to be instantiated.
 */
public class MathsTools {

    // ── Constants ─────────────────────────────────────────────────

    private static final double DEFAULT_VARIANCE_RATIO = 0.95;
    private static final int    POWER_ITERATION_STEPS  = 200;
    private static final long   RNG_SEED               = 0L;
    private static final double NORM_EPSILON            = 1e-12;
    private static final double EIGENVALUE_EPSILON      = 1e-10;

    private MathsTools() {}

    // ── Inner classes ──────────────────────────────────────────────

    /** Container returned by {@link #calculateEigenFacesWithValues}. */
    public static class EigenFacesResult {
        /** Eigenfaces in full image space, shape [K][N²]. */
        public final double[][] eigenFaces;
        /** Corresponding eigenvalues (variance per component), length K. */
        public final double[]   eigenValues;

        public EigenFacesResult(double[][] ef, double[] ev) {
            this.eigenFaces  = ef;
            this.eigenValues = ev;
        }
    }

    /** Container for the result of {@link #powerIteration}. */
    private static class EigenResult {
        double[]   values;
        double[][] vectors;
    }

    // ── Public API — PCA pipeline ──────────────────────────────────

    /**
     * Computes the mean (average) vector over a set of image vectors.
     *
     * @param images 2-D array of shape {@code [M][N²]} where each row is a flattened image
     * @return mean vector of length N²
     */
    public static double[] calculateMeanFace(double[][] images) {
        int M  = images.length;
        int N2 = images[0].length;
        double[] mean = new double[N2];
        for (double[] image : images)
            for (int j = 0; j < N2; j++)
                mean[j] += image[j];
        for (int j = 0; j < N2; j++)
            mean[j] /= M;
        return mean;
    }

    /**
     * Centres the dataset by subtracting the mean vector from every image vector.
     *
     * @param images 2-D array of shape {@code [M][N²]}
     * @param mean   mean vector of length N² from {@link #calculateMeanFace}
     * @return centred data matrix of shape {@code [M][N²]}
     */
    public static double[][] centerData(double[][] images, double[] mean) {
        int M  = images.length;
        int N2 = images[0].length;
        double[][] centered = new double[M][N2];
        for (int i = 0; i < M; i++)
            for (int j = 0; j < N2; j++)
                centered[i][j] = images[i][j] - mean[j];
        return centered;
    }

    /**
     * Computes the compact M×M surrogate covariance matrix {@code C = X·Xᵀ / M}.
     *
     * <p>Working in M×M space rather than N²×N² makes eigenvalue decomposition
     * tractable when N² ≫ M. The matrix is symmetric; only the upper triangle
     * is computed and then mirrored.
     *
     * @param dataCentered centred data matrix of shape {@code [M][N²]} from {@link #centerData}
     * @return symmetric covariance matrix of shape {@code [M][M]}
     */
    public static double[][] calculateCov(double[][] dataCentered) {
        int M  = dataCentered.length;
        int N2 = dataCentered[0].length;
        double[][] cov = new double[M][M];
        for (int i = 0; i < M; i++) {
            for (int j = i; j < M; j++) {
                double dot = 0.0;
                for (int k = 0; k < N2; k++)
                    dot += dataCentered[i][k] * dataCentered[j][k];
                dot /= M;
                cov[i][j] = dot;
                cov[j][i] = dot;
            }
        }
        return cov;
    }

    /**
     * Computes the K dominant eigenfaces in the M×M reduced space.
     *
     * @param covariance symmetric M×M covariance matrix from {@link #calculateCov}
     * @return 2-D array of shape {@code [K][M]} — eigenvectors in reduced space
     */
    public static double[][] calculateEigenFaces(double[][] covariance) {
        return powerIteration(covariance, DEFAULT_VARIANCE_RATIO).vectors;
    }

    /**
     * Computes the K dominant eigenfaces in full image space (N² dimensions)
     * using the surrogate eigenvector trick, also returning the retained eigenvalues.
     *
     * @param dataCentered  centred data matrix of shape {@code [M][N²]}
     * @param covariance    symmetric M×M covariance matrix
     * @param varianceRatio fraction of variance to retain, e.g. {@code 0.95}
     * @return {@link EigenFacesResult} with eigenfaces of shape {@code [K][N²]} and eigenvalues
     */
    public static EigenFacesResult calculateEigenFacesWithValues(double[][] dataCentered,
                                                                  double[][] covariance,
                                                                  double varianceRatio) {
        int M  = dataCentered.length;
        int N2 = dataCentered[0].length;

        EigenResult er       = powerIteration(covariance, varianceRatio);
        double[][] smallVecs = er.vectors;
        double[]   lambdas   = er.values;
        int K                = smallVecs.length;

        System.out.printf("  → K = %d eigenfaces retained (%.0f%% variance).%n", K, varianceRatio * 100);

        double[][] eigenFaces = new double[K][N2];
        for (int i = 0; i < K; i++) {
            for (int k = 0; k < N2; k++) {
                double val = 0.0;
                for (int j = 0; j < M; j++)
                    val += dataCentered[j][k] * smallVecs[i][j];
                eigenFaces[i][k] = val;
            }
            normalize(eigenFaces[i]);
        }
        return new EigenFacesResult(eigenFaces, lambdas);
    }

    /** Overload with default {@value #DEFAULT_VARIANCE_RATIO} variance ratio. */
    public static EigenFacesResult calculateEigenFacesWithValues(double[][] dataCentered,
                                                                  double[][] covariance) {
        return calculateEigenFacesWithValues(dataCentered, covariance, DEFAULT_VARIANCE_RATIO);
    }

    /**
     * Convenience wrapper returning only the eigenfaces (no eigenvalues).
     *
     * @param dataCentered centred data matrix of shape {@code [M][N²]}
     * @param covariance   symmetric M×M covariance matrix
     * @return eigenfaces of shape {@code [K][N²]}
     */
    public static double[][] calculateEigenFacesFromCentered(double[][] dataCentered,
                                                              double[][] covariance) {
        return calculateEigenFacesWithValues(dataCentered, covariance, DEFAULT_VARIANCE_RATIO).eigenFaces;
    }

    /**
     * Projects a centred image vector onto the eigenface subspace.
     *
     * @param vector     centred, flattened image vector of length N²
     * @param eigenFaces eigenface basis of shape {@code [K][N²]}
     * @return weight (coordinate) vector of length K
     */
    public static double[] project(double[] vector, double[][] eigenFaces) {
        int K = eigenFaces.length;
        double[] weights = new double[K];
        for (int i = 0; i < K; i++) {
            double dot = 0.0;
            for (int j = 0; j < vector.length; j++)
                dot += eigenFaces[i][j] * vector[j];
            weights[i] = dot;
        }
        return weights;
    }

    /**
     * Computes the Euclidean distance between two projections in eigenface space.
     *
     * @param v1 first vector
     * @param v2 second vector
     * @return non-negative Euclidean distance {@code ‖v1 − v2‖₂}
     */
    public static double calculateDistance(double[] v1, double[] v2) {
        double sum = 0.0;
        for (int i = 0; i < v1.length; i++) {
            double d = v1[i] - v2[i];
            sum += d * d;
        }
        return Math.sqrt(sum);
    }

    // ── Private — power iteration ──────────────────────────────────

    /**
     * Extracts eigenpairs of a symmetric matrix via power iteration with deflation,
     * retaining the K smallest set whose cumulative variance reaches {@code varianceRatio}.
     *
     * <p>Per eigenpair: initialise a random unit vector (seeded), iterate
     * {@code w = B·v; v = w/‖w‖} for {@value #POWER_ITERATION_STEPS} steps,
     * estimate λ via Rayleigh quotient, then deflate {@code B ← B − λ·v·vᵀ}.
     *
     * @param A             symmetric square matrix of size M×M
     * @param varianceRatio fraction of total positive variance to retain
     * @return {@link EigenResult} with K eigenvalues and eigenvectors
     */
    private static EigenResult powerIteration(double[][] A, double varianceRatio) {
        int M = A.length;
        double[][] B       = deepCopy(A);
        double[]   allValues  = new double[M];
        double[][] allVectors = new double[M][M];
        Random rng = new Random(RNG_SEED);

        for (int k = 0; k < M; k++) {
            double[] v = new double[M];
            for (int i = 0; i < M; i++) v[i] = rng.nextDouble() - 0.5;
            normalize(v);

            double lambda = 0.0;
            for (int iter = 0; iter < POWER_ITERATION_STEPS; iter++) {
                double[] w = matVec(B, v);
                lambda = dot(v, w);
                double n = norm(w);
                if (n < EIGENVALUE_EPSILON) break;
                for (int i = 0; i < M; i++) v[i] = w[i] / n;
            }

            allValues[k]  = lambda;
            allVectors[k] = v.clone();

            for (int i = 0; i < M; i++)
                for (int j = 0; j < M; j++)
                    B[i][j] -= lambda * v[i] * v[j];
        }

        double total = 0.0;
        for (double ev : allValues) if (ev > 0) total += ev;

        int K = 1;
        if (total > 0) {
            double cumul = 0.0;
            for (int i = 0; i < M; i++) {
                if (allValues[i] > 0) cumul += allValues[i];
                K = i + 1;
                if (cumul / total >= varianceRatio) break;
            }
        }
        K = Math.max(1, Math.min(K, M));

        EigenResult result = new EigenResult();
        result.values  = Arrays.copyOf(allValues,  K);
        result.vectors = Arrays.copyOf(allVectors, K);
        return result;
    }

    // ── Private — vector/matrix helpers ───────────────────────────

    /**
     * Multiplies a square matrix {@code A} by a column vector {@code v}.
     *
     * @param A square matrix of size n×n
     * @param v vector of length n
     * @return result vector {@code A·v}
     */
    private static double[] matVec(double[][] A, double[] v) {
        int n = A.length;
        double[] res = new double[n];
        for (int i = 0; i < n; i++) {
            double s = 0.0;
            for (int j = 0; j < n; j++) s += A[i][j] * v[j];
            res[i] = s;
        }
        return res;
    }

    /**
     * Computes the dot product of two vectors of equal length.
     *
     * @param a first vector
     * @param b second vector
     * @return scalar dot product {@code aᵀ·b}
     */
    private static double dot(double[] a, double[] b) {
        double s = 0.0;
        for (int i = 0; i < a.length; i++) s += a[i] * b[i];
        return s;
    }

    /**
     * Returns the L2 norm of a vector.
     *
     * @param v input vector
     * @return {@code ‖v‖₂}
     */
    private static double norm(double[] v) { return Math.sqrt(dot(v, v)); }

    /**
     * Normalises a vector in-place to unit L2 norm.
     * No-op when the norm is below {@value #NORM_EPSILON}.
     *
     * @param v vector to normalise in-place
     */
    private static void normalize(double[] v) {
        double n = norm(v);
        if (n > NORM_EPSILON) for (int i = 0; i < v.length; i++) v[i] /= n;
    }

    /**
     * Returns a deep copy of a 2-D array.
     *
     * @param src source 2-D array
     * @return independent copy with the same dimensions and values
     */
    private static double[][] deepCopy(double[][] src) {
        double[][] dst = new double[src.length][];
        for (int i = 0; i < src.length; i++) dst[i] = src[i].clone();
        return dst;
    }
}