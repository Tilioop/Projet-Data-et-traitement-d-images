package tools;

public class MathsTools {

    // ──────────────────────────────────────────────────────────────
    // 1. Visage moyen
    // ──────────────────────────────────────────────────────────────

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

    // ──────────────────────────────────────────────────────────────
    // 2. Centrage
    // ──────────────────────────────────────────────────────────────

    public static double[][] centerData(double[][] images, double[] mean) {
        int M  = images.length;
        int N2 = images[0].length;
        double[][] centered = new double[M][N2];
        for (int i = 0; i < M; i++)
            for (int j = 0; j < N2; j++)
                centered[i][j] = images[i][j] - mean[j];
        return centered;
    }

    // ──────────────────────────────────────────────────────────────
    // 3. Matrice de covariance réduite  C = (1/M) · X · Xᵀ  (M×M)
    // ──────────────────────────────────────────────────────────────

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

    // ──────────────────────────────────────────────────────────────
    // 4a. Signature conservée (espace réduit M×M)
    // ──────────────────────────────────────────────────────────────

    public static double[][] calculateEigenFaces(double[][] covariance) {
        EigenResult er = powerIteration(covariance);
        return er.vectors;   // K × M dans l'espace réduit
    }

    // ──────────────────────────────────────────────────────────────
    // 4b. Eigenfaces finales dans l'espace image (K × N²)
    // ──────────────────────────────────────────────────────────────

    public static double[][] calculateEigenFacesFromCentered(double[][] dataCentered,
                                                              double[][] covariance) {
        int M  = dataCentered.length;
        int N2 = dataCentered[0].length;

        // Vecteurs propres de C (K × M) + valeurs propres pour choisir K
        EigenResult er = powerIteration(covariance);
        double[][] smallVecs = er.vectors;   // K × M
        int K = smallVecs.length;

        System.out.printf("  → K = %d eigenfaces retenues (95%% variance).%n", K);

        // Remontée : ε_i = Xᵀ · v_i  puis normalisation L2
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

    // ──────────────────────────────────────────────────────────────
    // 5. Projection
    // ──────────────────────────────────────────────────────────────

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

    // ──────────────────────────────────────────────────────────────
    // 6. Distance euclidienne
    // ──────────────────────────────────────────────────────────────

    public static double calculateDistance(double[] v1, double[] v2) {
        double sum = 0.0;
        for (int i = 0; i < v1.length; i++) {
            double d = v1[i] - v2[i];
            sum += d * d;
        }
        return Math.sqrt(sum);
    }

    // ══════════════════════════════════════════════════════════════
    //  Power Iteration avec déflation + sélection K correcte
    // ══════════════════════════════════════════════════════════════

    private static class EigenResult {
        double[]   values;   // valeurs propres triées décroissant
        double[][] vectors;  // K × M vecteurs propres correspondants
    }

    /**
     * Extrait TOUS les vecteurs propres significatifs par power iteration + déflation,
     * puis sélectionne les K premiers couvrant 95% de la variance.
     */
    private static EigenResult powerIteration(double[][] A) {
        int M = A.length;
        double[][] B = deepCopy(A);

        double[]   allValues  = new double[M];
        double[][] allVectors = new double[M][M];

        java.util.Random rng = new java.util.Random(0);

        for (int k = 0; k < M; k++) {
            // Vecteur initial reproductible
            double[] v = new double[M];
            for (int i = 0; i < M; i++) v[i] = rng.nextDouble() - 0.5;
            normalize(v);

            // Power iteration — 200 itérations, convergence quasi-garantie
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

            // Déflation : retire la composante trouvée
            for (int i = 0; i < M; i++)
                for (int j = 0; j < M; j++)
                    B[i][j] -= lambda * v[i] * v[j];
        }

        // Sélection K via variance cumulée ≥ 95%  (sur les valeurs propres réelles)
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

    // ── Utilitaires ───────────────────────────────────────────────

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