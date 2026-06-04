package app;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import tools.ImageTools;
import tools.MathsTools;

/**
 * PCA-based face recognition engine.
 *
 * <p>The recognizer follows the classic Eigenfaces pipeline:
 * <ol>
 *   <li>Images are resized, converted to grayscale and flattened into vectors.</li>
 *   <li>The mean face is subtracted to centre the data.</li>
 *   <li>A compact covariance matrix is built and its eigenfaces are computed.</li>
 *   <li>Every training image is projected onto the eigenface subspace.</li>
 *   <li>At query time the input image is projected and its nearest neighbours in that
 *       subspace are returned as {@link Match} objects.</li>
 * </ol>
 *
 * <p>Usage:
 * <pre>{@code
 *   FaceRecognizer fr = new FaceRecognizer(dataset, 1500.0);
 *   fr.train();
 *   Person p = fr.identifyPerson(queryImage);
 * }</pre>
 */
public class FaceRecognizer {

    private DataSet dataset;
    private final double threshold;
    private double[][] trainingProjections;
    private Person[] trainingLabels;

    /**
     * A single recognition result pairing a candidate {@link Person} with a
     * similarity score and the raw eigenface-space distance.
     *
     * <p>Instances are naturally ordered by ascending score so that
     * {@code Collections.sort} produces a worst-first list; callers that want
     * best-first should sort with {@link Comparator#reverseOrder()}.
     */
    public static class Match implements Comparable<Match> {

        public final Person person;
        public final double score;
        public final double distance;

        /**
         * Constructs a new Match.
         *
         * @param person   the candidate person
         * @param score    normalized similarity score in {@code [0.0, 1.0]}
         * @param distance raw Euclidean distance in eigenface space
         */
        public Match(Person person, double score, double distance) {
            this.person   = person;
            this.score    = score;
            this.distance = distance;
        }

        /**
         * Compares this match to another by ascending score (worst match first).
         *
         * @param o the other match
         * @return negative if this score is lower, zero if equal, positive if higher
         */
        @Override
        public int compareTo(Match o) {
            return Double.compare(this.score, o.score);
        }

        /**
         * Returns a human-readable summary including the person's name, the
         * percentage score and the raw distance.
         *
         * @return formatted string representation
         */
        @Override
        public String toString() {
            return String.format("Match{person=%s %s, score=%.1f%%, dist=%.2f}",
                    person.getFirstName(), person.getLastName(),
                    score * 100, distance);
        }
    }

    
    /**
     * Creates a new FaceRecognizer bound to the given dataset.
     *
     * <p>{@link #train()} must be called before any identification method.
     *
     * @param dataset   the labelled image dataset used for training
     * @param threshold maximum Euclidean distance in eigenface space that is
     *                  still considered a valid match; tune this value based
     *                  on the dataset size and desired false-positive rate
     */
    public FaceRecognizer(DataSet dataset, double threshold) {
        this.dataset   = dataset;
        this.threshold = threshold;
    }

    private static final int RESIZE_TARGET = 64;

    public double getThreshold() { return threshold; }
    public DataSet getDataSet() { return dataset; }

    /**
     * Trains the recognizer using all images currently stored in the dataset.
     *
     * <p>The training pipeline:
     * <ol>
     *   <li>Resize each image to {@value #RESIZE_TARGET}×{@value #RESIZE_TARGET},
     *       convert to grayscale and flatten to a 1-D vector.</li>
     *   <li>Compute and store the mean face vector.</li>
     *   <li>Subtract the mean from every image vector (centring).</li>
     *   <li>Build the compact M×M covariance matrix.</li>
     *   <li>Derive the eigenfaces in full image space.</li>
     *   <li>Project every centred training vector onto the eigenface subspace and
     *       record the result together with its person label.</li>
     * </ol>
     *
     * <p>After this method returns, {@link #trainingProjections} and
     * {@link #trainingLabels} are populated and identification methods may be
     * called.
     */
    public void train() {
        List<Image>  images = dataset.getImages();
        List<Person> people = dataset.getPeople();
        int n = images.size();

        // 1. Resize --> grayscale --> flatten
        double[][] matrix = new double[n][];
        for (int i = 0; i < n; i++) {
            Image resized = ImageTools.resize(images.get(i), RESIZE_TARGET);
            Image gray    = ImageTools.convertGray(resized);
            matrix[i]     = ImageTools.vectorize(gray);
        }

        // 2. Mean face
        double[] mean = MathsTools.calculateMeanFace(matrix);
        dataset.setMeanFace(mean);

        // 3. Centre the data
        double[][] centered = MathsTools.centerData(matrix, mean);

        // 4. Compact M×M covariance matrix
        double[][] cov = MathsTools.calculateCov(centered);

        // 5. Eigenfaces in image space
        double[][] eigenFaces = MathsTools.calculateEigenFacesFromCentered(centered, cov);
        dataset.setEigenFaces(eigenFaces);

        // 6. Project every training image and store its label
        trainingProjections = new double[n][];
        trainingLabels      = new Person[n];
        for (int i = 0; i < n; i++) {
            trainingProjections[i] = MathsTools.project(centered[i], eigenFaces);
            int imgPersonId = images.get(i).getId();
            trainingLabels[i] = people.stream().filter(p->p.getId()==imgPersonId).findFirst().orElse(people.get(0));
        }

        System.out.printf("Training complete: %d images, %d eigenfaces.%n", n, eigenFaces.length);
    }

    /**
     * Identifies the most likely person in the given image.
     *
     * <p>Internally delegates to {@link #getTopMatches(Image, int)} and
     * accepts the best match only if its raw distance is within
     * {@link #threshold}.
     *
     * @param img the query image to identify
     * @return the best matching {@link Person}, or {@code null} if the nearest
     *         training image is farther than the configured threshold
     * @throws IllegalStateException if {@link #train()} has not been called yet
     */
    public Person identifyPerson(Image img) {
        List<Match> top = getTopMatches(img, 1);
        if (top.isEmpty()) return null;
        Match best = top.get(0);
        return best.distance <= threshold ? best.person : null;
    }

    /**
     * Returns the {@code topN} best matching persons for the given query image,
     * sorted by descending similarity score.
     *
     * <p>The score is min-max normalized across all training images so that
     * {@code 1.0} corresponds to zero distance (identical image) and {@code 0.0}
     * corresponds to the farthest training image.  When all distances are
     * practically equal (range &lt; 1e-9) every score is set to {@code 1.0}.
     *
     * <p>Duplicate persons are deduplicated: only the entry with the highest
     * score for each person is kept, so the returned list may contain fewer than
     * {@code topN} elements when the dataset has fewer distinct persons.
     *
     * @param img  the query image to identify
     * @param topN maximum number of distinct persons to return
     * @return list of at most {@code topN} matches sorted by descending score
     * @throws IllegalStateException if {@link #train()} has not been called yet
     */
    
    public List<Match> getTopMatches(Image img, int topN) {
        if (trainingProjections == null) {
            throw new IllegalStateException("Model has not been trained. Call train() first.");
        }

        double[]   mean       = dataset.getMeanFace();
        double[][] eigenFaces = dataset.getEigenFaces();

        // Pre-process the query image: resize --> grayscale --> flatten --> centre
        Image    resized   = ImageTools.resize(img, RESIZE_TARGET);
        double[] vector    = ImageTools.vectorize(ImageTools.convertGray(resized));
        double[] centered  = new double[vector.length];
        for (int i = 0; i < vector.length; i++) centered[i] = vector[i] - mean[i];

        // Project query onto the eigenface subspace
        double[] projection = MathsTools.project(centered, eigenFaces);

        // Compute Euclidean distances to every training projection
        int      n = trainingProjections.length;
        double[] distances = new double[n];
        double   minDist   = Double.MAX_VALUE;
        double   maxDist   = 0.0;
        for (int i = 0; i < n; i++) {
            distances[i] = MathsTools.calculateDistance(projection, trainingProjections[i]);
            if (distances[i] < minDist) minDist = distances[i];
            if (distances[i] > maxDist) maxDist = distances[i];
        }

        System.out.printf("  [DEBUG] distances min=%.2f  max=%.2f%n", minDist, maxDist);

        // Min-max normalize: score 1.0 = closest, 0.0 = farthest
        double range = maxDist - minDist;
        List<Match> matches = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double score = (range > 1e-9) ? (maxDist - distances[i]) / range : 1.0;
            matches.add(new Match(trainingLabels[i], score, distances[i]));
        }

        // Sort descending, deduplicate by person (keep best score per person)
        matches.sort(Comparator.reverseOrder());
        List<Match>   deduped = new ArrayList<>();
        List<Integer> seen    = new ArrayList<>();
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
