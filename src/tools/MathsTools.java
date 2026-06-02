package tools;
import org.ejml.simple.SimpleMatrix;
public class MathsTools {

    /**
     * Calculate the mean vector of each images of the dataset
     * @param images : 2D table : each row is a flattened image
     * @return mean vector (lenght = number of pixels)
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
     * Center the data by substracting the mean vector on each image.
     * @param images : 2D table of the flattened images
     * @param mean : mean vector calculated by the calculateMeanFace function
     * @return 2D table centered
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
     * Calculate the covariance matrix of the centerd data.
     * @param dataCentered : centered data (from centerData)
     * @return square covariance matrix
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
     * Calculate the eigenfaces (main eigenvectors) from the covariance matrix.
     * @param covariance : covariance matrix
     * @return 2D table of the eigenfaces (each row = an eigenvector)
     */
    public static double[][] calculateEigenFaces(double[][] covariance) {
        EigenResult er = powerIteration(covariance);
        return er.vectors;   // K × M dans l'espace réduit
    }
    
    /**
     * Calculate the eigenfaces from the centered data
     * @param dataCentered : centered data (from centerData)
     * @param covariance : covariance matrix (from calculateCov)
     * @return 2D table of the centered eigenfaces (each row = a centered eigenvector)
     */
    public static double[][] calculateEigenFacesFromCentered(double[][] dataCentered,
                                                              double[][] covariance) {
        int M  = dataCentered.length;
        int N2 = dataCentered[0].length;

        // eigenvectors of C (K × M) + eigenvalues to chose K
        EigenResult er = powerIteration(covariance);
        double[][] smallVecs = er.vectors;   // K × M
        int K = smallVecs.length;

        System.out.printf("  → K = %d eigenfaces retenues (95%% variance).%n", K);

        // Calculate : ε_i = Xᵀ · v_i  then normalize L2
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
        return eigenFaces;
    }

    /**
     * Project a vector in the eigenfaces space.
     * @param vector : centered flattened image
     * @param eigenFaces : eigenfaces calculated
     * @return projection's coordonates (weigh vectors)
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
     * Calculate the euclidiean distance between two vectors.
     * @param v1 : first vector
     * @param v2 : second vector
     * @return euclidean distance
     */
    public static double calculateDistance(double[] v1, double[] v2) {
        double sum = 0.0;
        for (int i = 0; i < v1.length; i++) {
            double d = v1[i] - v2[i];
            sum += d * d;
        }
        return Math.sqrt(sum);
    }
    //  ───── Power Iteration with deflation + correct K selection ─────

    private static class EigenResult {
        double[]   values;   // eigenvalues sorted in a descending way
        double[][] vectors;  // K × M correspondants eigenvectors 
    }

    /**
     * Extract EVERY significants eigenvectors by power iteration + deflation,
     * then select the K first that cover 95% of the variance.
     */
    private static EigenResult powerIteration(double[][] A) {
        int M = A.length;
        double[][] B = deepCopy(A);

        double[]   allValues  = new double[M];
        double[][] allVectors = new double[M][M];

        java.util.Random rng = new java.util.Random(0);

        for (int k = 0; k < M; k++) {
            // Initial reproductible vector
            double[] v = new double[M];
            for (int i = 0; i < M; i++) v[i] = rng.nextDouble() - 0.5;
            normalize(v);

            // Power iteration on 200 iterations, the method converge
            double lambda = 0.0;
            for (int iter = 0; iter < 200; iter++) {
                double[] w = matVec(B, v);
                lambda = dot(v, w);          // Rayleigh quotient
                double n = norm(w);
                if (n < 1e-10) break;
                for (int i = 0; i < M; i++) v[i] = w[i] / n;
            }

            allValues[k]  = lambda;
            allVectors[k] = v.clone();

            // Deflation : delete the found composante
            for (int i = 0; i < M; i++)
                for (int j = 0; j < M; j++)
                    B[i][j] -= lambda * v[i] * v[j];
        }

        // Select K with cumulated variance ≥ 95%  (on the real eigenvalues)
        double total = 0.0;
        for (double ev : allValues) if (ev > 0) total += ev;

        int K = 1;
        if (total > 0) {
            double cumul = 0.0;
            for (int i = 0; i < M; i++) {
                if (allValues[i] > 0) cumul += allValues[i];
                K = i + 1;
                if (cumul / total >= 0.95) break;
            }
        }
        K = Math.max(1, Math.min(K, M));

        EigenResult result = new EigenResult();
        result.values  = java.util.Arrays.copyOf(allValues,  K);
        result.vectors = java.util.Arrays.copyOf(allVectors, K);
        return result;
    }

    // ── Utilities ───────────────────────────────────────────────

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

    private static double dot(double[] a, double[] b) {
        double s = 0.0;
        for (int i = 0; i < a.length; i++) s += a[i] * b[i];
        return s;
    }

    private static double norm(double[] v) { return Math.sqrt(dot(v, v)); }

    private static void normalize(double[] v) {
        double n = norm(v);
        if (n > 1e-12) for (int i = 0; i < v.length; i++) v[i] /= n;
    }

    private static double[][] deepCopy(double[][] src) {
        double[][] dst = new double[src.length][];
        for (int i = 0; i < src.length; i++) dst[i] = src[i].clone();
        return dst;
    }
}
