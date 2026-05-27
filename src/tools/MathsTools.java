package tools;

public class MathsTools {

    /**
     * Calcule le vecteur moyen de toutes les images du dataset.
     * @param images tableau 2D : chaque ligne est une image aplatie
     * @return vecteur moyen (taille = nombre de pixels)
     */
    public static double[] calculateMeanFace(double[][] images) {
        // TODO : implémenter
        return null;
    }

    /**
     * Centre les données en soustrayant le vecteur moyen à chaque image.
     * @param images tableau 2D des images aplaties
     * @param mean   vecteur moyen calculé par calculateMeanFace
     * @return tableau 2D centré
     */
    public static double[][] centerData(double[][] images, double[] mean) {
        // TODO : implémenter
        return null;
    }

    /**
     * Calcule la matrice de covariance des données centrées.
     * @param dataCentered données centrées (issues de centerData)
     * @return matrice de covariance carrée
     */
    public static double[][] calculateCov(double[][] dataCentered) {
        // TODO : implémenter
        return null;
    }

    /**
     * Calcule les eigenfaces (vecteurs propres principaux) à partir de la matrice de covariance.
     * @param covariance matrice de covariance
     * @return tableau 2D des eigenfaces (chaque ligne = un vecteur propre)
     */
    public static double[][] calculateEigenFaces(double[][] covariance) {
        // TODO : implémenter
        return null;
    }

    /**
     * Projette un vecteur dans l'espace des eigenfaces.
     * @param vector     image aplatie (centrée)
     * @param eigenFaces les eigenfaces calculées
     * @return coordonnées de la projection (vecteur de poids)
     */
    public static double[] project(double[] vector, double[][] eigenFaces) {
        // TODO : implémenter
        return null;
    }

    /**
     * Calcule la distance euclidienne entre deux vecteurs.
     * @param v1 premier vecteur
     * @param v2 deuxième vecteur
     * @return distance euclidienne
     */
    public static double calculateDistance(double[] v1, double[] v2) {
        // TODO : implémenter
        return 0.0;
    }
}
