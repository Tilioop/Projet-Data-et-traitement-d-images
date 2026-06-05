package tools;

/**
 * Stateless mathematical utility class implementing the linear-algebra
 * operations required by the Eigenfaces PCA pipeline.
 *
 * <p>The typical call order in {@link app.FaceRecognizer#train()} is:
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

    /** Prevents instantiation of this utility class. */
    private MathsTools() {}

    // ──────────────────────────────────────────────────────────────
    //  Public API
    // ──────────────────────────────────────────────────────────────

    /**
     * Computes the mean (average) vector over a set of image vectors.
     *
     * <p>Each row of {@code images} is a flattened image of length N².
     * The returned vector {@code mean[j]} is the arithmetic mean of
     * {@code images[0][j], images[1][j], …, images[M-1][j]}.
     *
     * @param images 2-D array of shape {@code [M][N²]} where each row is a
     *               flattened image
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
     * <p>The returned matrix has the same dimensions as {@code images}.
     * Centring is a prerequisite for computing a zero-mean covariance matrix.
     *
     * @param images 2-D array of shape {@code [M][N²]} — the raw image vectors
     * @param mean   mean vector of length N² computed by {@link #calculateMeanFace}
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
     * Computes the compact M×M surrogate covariance matrix {@code C = X·Xᵀ / M}
     * where {@code X} is the centred data matrix.
     *
     * <p>Working in the M×M space (number of training images) rather than the
     * N²×N² pixel space makes eigenvalue decomposition tractable when N² ≫ M.
     * The matrix is symmetric, so only the upper triangle is computed and then
     * mirrored.
     *
     * @param dataCentered centred data matrix of shape {@code [M][N²]} from
     *                     {@link #centerData}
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
     * Computes the K dominant eigenfaces directly in the M×M reduced space.
     *
     * <p>Eigenfaces are the K principal eigenvectors of the surrogate covariance
     * matrix, expressed in the M-dimensional space.  This variant is used when
     * only the covariance matrix is available and the centred data is not needed
     * afterwards.
     *
     * <p>For most pipeline uses, prefer {@link #calculateEigenFacesFromCentered}
     * which projects the eigenvectors back to full N²-dimensional image space.
     *
     * @param covariance symmetric M×M covariance matrix from {@link #calculateCov}
     * @return 2-D array of shape {@code [K][M]} where each row is an eigenvector
     *         in the reduced M-dimensional space
     */
    public static double[][] calculateEigenFaces(double[][] covariance) {
        EigenResult er = powerIteration(covariance, 0.95);
        return er.vectors;
    }

    /**
     * Computes the K dominant eigenfaces in full image space (N² dimensions)
     * using the surrogate eigenvector trick.
     *
     * <p>The surrogate trick: eigenvectors {@code v_i} of the M×M compact
     * covariance matrix are lifted back to image space via
     * {@code ε_i = Xᵀ · v_i}, where {@code X} is the centred data matrix.
     * Each resulting vector is then L2-normalised so that projections are
     * independent of the training-set scale.
     *
     * <p>The number of retained eigenfaces K is chosen automatically as the
     * smallest K such that the cumulative explained variance reaches 95 %.
     *
     * @param dataCentered centred data matrix of shape {@code [M][N²]} from
     *                     {@link #centerData}
     * @param covariance   symmetric M×M covariance matrix from {@link #calculateCov}
     * @return 2-D array of shape {@code [K][N²]} where each row is a unit-norm
     *         eigenface in full image space
     */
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

    /**
     * Same as {@link #calculateEigenFacesFromCentered} but also returns the K
     * retained eigenvalues needed for the Hotelling T² threshold.
     *
     * @param varianceRatio fraction of variance to retain, e.g. 0.95 for 95%
     */
    public static EigenFacesResult calculateEigenFacesWithValues(double[][] dataCentered,
                                                                   double[][] covariance,
                                                                   double varianceRatio) {
        int M  = dataCentered.length;
        int N2 = dataCentered[0].length;

        EigenResult er = powerIteration(covariance, varianceRatio);
        double[][] smallVecs = er.vectors;
        double[]   lambdas   = er.values;
        int K = smallVecs.length;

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

    /** Overload with default 95% variance. */
    public static EigenFacesResult calculateEigenFacesWithValues(double[][] dataCentered,
                                                                   double[][] covariance) {
        return calculateEigenFacesWithValues(dataCentered, covariance, 0.95);
    }

    public static double[][] calculateEigenFacesFromCentered(double[][] dataCentered,
                                                              double[][] covariance) {
        return calculateEigenFacesWithValues(dataCentered, covariance, 0.95).eigenFaces;
    }

    /**
     * Projects a centred image vector onto the eigenface subspace.
     *
     * <p>Each weight {@code weights[i] = eigenFaces[i] · vector} is the
     * coordinate of {@code vector} along the i-th eigenface axis.  The
     * resulting weight vector is the compact representation used for
     * recognition.
     *
     * @param vector     centred, flattened image vector of length N²
     * @param eigenFaces eigenface basis of shape {@code [K][N²]} from
     *                   {@link #calculateEigenFacesFromCentered}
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
     * Computes the Euclidean distance between two vectors of equal length.
     *
     * <p>Used to measure similarity between two projections in eigenface space:
     * a smaller distance means a closer match.
     *
     * @param v1 first vector (e.g. query projection)
     * @param v2 second vector (e.g. training projection)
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

    // ──────────────────────────────────────────────────────────────
    //  Private: Power Iteration with deflation + K selection
    // ──────────────────────────────────────────────────────────────

    /**
     * Container for the result of {@link #powerIteration}: a set of K
     * eigenvalues (descending) and their corresponding eigenvectors.
     */
    private static class EigenResult {
        /** Eigenvalues sorted in descending order, length K. */
        double[] values;
        /** Corresponding eigenvectors, shape {@code [K][M]}. */
        double[][] vectors;
    }

    /**
     * Extracts all significant eigenpairs of a symmetric matrix using power
     * iteration with deflation, then retains the K smallest set whose
     * cumulative variance reaches at least 95 %.
     *
     * <p>Algorithm per eigenpair:
     * <ol>
     *   <li>Initialise a random unit vector (seeded for reproducibility).</li>
     *   <li>Iterate {@code w = B·v; v = w / ‖w‖} for 200 steps — sufficient
     *       for the method to converge on well-conditioned covariance matrices.</li>
     *   <li>Estimate the eigenvalue via the Rayleigh quotient {@code λ = vᵀ·B·v}.</li>
     *   <li>Deflate: {@code B ← B − λ·v·vᵀ} to expose the next eigenvector.</li>
     * </ol>
     *
     * @param A symmetric square matrix of size M×M
     * @return {@link EigenResult} containing K eigenvalues and eigenvectors
     */
    private static EigenResult powerIteration(double[][] A, double varianceRatio) {
        int M = A.length;
        double[][] B = deepCopy(A);

        double[]   allValues  = new double[M];
        double[][] allVectors = new double[M][M];

        java.util.Random rng = new java.util.Random(0);

        for (int k = 0; k < M; k++) {
            // Reproducible random initial vector
            double[] v = new double[M];
            for (int i = 0; i < M; i++) v[i] = rng.nextDouble() - 0.5;
            normalize(v);

            // 200 iterations are enough for convergence on typical covariance matrices
            double lambda = 0.0;
            for (int iter = 0; iter < 200; iter++) {
                double[] w = matVec(B, v);
                lambda = dot(v, w);
                double n = norm(w);
                if (n < 1e-10) break;
                for (int i = 0; i < M; i++) v[i] = w[i] / n;
            }

            allValues[k]  = lambda;
            allVectors[k] = v.clone();

            // Deflation: remove the found component so the next iteration finds the next one
            for (int i = 0; i < M; i++)
                for (int j = 0; j < M; j++)
                    B[i][j] -= lambda * v[i] * v[j];
        }

        // Keep the K smallest set covering ≥ varianceRatio of total positive variance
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
        result.values  = java.util.Arrays.copyOf(allValues,  K);
        result.vectors = java.util.Arrays.copyOf(allVectors, K);
        return result;
    }

    // ──────────────────────────────────────────────────────────────
    //  Private helpers
    // ──────────────────────────────────────────────────────────────

    /**
     * Multiplies a square matrix {@code A} by a column vector {@code v}.
     *
     * @param A square matrix of size n×n
     * @param v vector of length n
     * @return result vector {@code A·v} of length n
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
     * Returns the L2 norm (Euclidean length) of a vector.
     *
     * @param v input vector
     * @return {@code ‖v‖₂ = √(vᵀ·v)}
     */
    private static double norm(double[] v) { return Math.sqrt(dot(v, v)); }

    /**
     * Normalises a vector in-place to unit L2 norm.
     * Has no effect when the norm is below {@code 1e-12} (near-zero vector).
     *
     * @param v vector to normalise in-place
     */
    private static void normalize(double[] v) {
        double n = norm(v);
        if (n > 1e-12) for (int i = 0; i < v.length; i++) v[i] /= n;
    }

    /**
     * Returns a deep copy of a 2-D array (each row is cloned independently).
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