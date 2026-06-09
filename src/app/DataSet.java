package app;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

/**
 * Holds all labelled images and people that form the training corpus, along
 * with the PCA artefacts (mean face and eigenfaces) produced after training.
 *
 * <h2>File naming convention</h2>
 * <p>Images must follow the pattern {@code firstname_lastname_XXXX.jpg} (or
 * {@code .png} / {@code .jpeg}), e.g. {@code Franck_Bazoge_0001.jpg}. The
 * first two underscore-separated tokens are parsed as first and last name; the
 * trailing token is a sequence number that is ignored. Files that do not match
 * this pattern are skipped with a warning.
 *
 * <h2>Loading</h2>
 * <p>The constructor scans the given directory, creates one {@link Person} per
 * unique {@code firstname_lastname} pair (with an auto-incremented id), and
 * loads each image as an {@link Image} whose id matches its person's id. Files
 * are processed in alphabetical order so that the result is reproducible across
 * runs.
 *
 * <h2>PCA artefacts</h2>
 * <p>The fields {@link #meanFace} and {@link #eigenFaces} are {@code null} until
 * {@link FaceRecognizer#train()} populates them via the setters.
 */
public class DataSet {

    // ── Constants ──────────────────────────────────────────────────

    private static final String DEFAULT_DATASET_PATH = "DataSets/original";

    // ── Fields ─────────────────────────────────────────────────────

    private double[][] eigenFaces;
    private double[]   eigenValues;
    private double[]   meanFace;
    private List<Image>  images;
    private List<Person> people;

    // ── Constructors ───────────────────────────────────────────────

    /**
     * Loads a labelled image dataset from the given directory.
     *
     * @param sPath path to the directory containing labelled image files
     * @throws IOException if the directory does not exist, contains no
     *                     recognisable images, or a file cannot be read
     */
    public DataSet(String sPath) throws IOException {
        this.images = new ArrayList<>();
        this.people = new ArrayList<>();

        File       dir   = new File(sPath);
        List<File> files = listImageFiles(dir);

        if (files.isEmpty()) {
            throw new IOException("No images found in: " + sPath);
        }

        Map<String, Person> personMap      = new LinkedHashMap<>();
        int                 personIdCounter = 0;

        for (File f : files) {
            String   baseName = f.getName().replaceAll("\\.[^.]+$", "");
            String[] parts    = baseName.split("_");

            if (parts.length < 3) {
                System.err.println("Unrecognised filename, skipped: " + f.getName());
                continue;
            }

            String firstname = capitalize(parts[0]);
            String lastname  = capitalize(parts[1]);
            String key       = firstname + "_" + lastname;

            if (!personMap.containsKey(key)) {
                Person p = new Person(personIdCounter++, firstname, lastname, f.getParent());
                personMap.put(key, p);
                this.people.add(p);
            }

            Person person = personMap.get(key);
            Image  img    = readImageFile(f, person.getId());
            if (img != null) this.images.add(img);
        }

        System.out.printf("DataSet loaded: %d images, %d individuals.%n",
                images.size(), people.size());
    }

    /**
     * Convenience constructor that loads the default dataset from
     * {@value #DEFAULT_DATASET_PATH}.
     *
     * @throws IOException if the default directory cannot be read
     */
    public DataSet() throws IOException {
        this(DEFAULT_DATASET_PATH);
    }

    // ── Getters / Setters ──────────────────────────────────────────

    public double[][] getEigenFaces()              { return eigenFaces; }
    public void       setEigenFaces(double[][] e)  { this.eigenFaces = e; }
    public double[]   getEigenValues()             { return eigenValues; }
    public void       setEigenValues(double[] v)   { this.eigenValues = v; }
    public double[]   getMeanFace()                { return meanFace; }
    public void       setMeanFace(double[] m)      { this.meanFace = m; }
    public List<Image>  getImages()                { return images; }
    public List<Person> getPeople()                { return people; }

    // ── Public API — dataset mutation ──────────────────────────────

    /**
     * Appends an image to the dataset.
     *
     * @param img the image to add
     */
    public void addImage(Image img) { images.add(img); }

    /**
     * Appends a person to the dataset.
     *
     * @param p the person to add
     */
    public void addPerson(Person p) { people.add(p); }

    /**
     * Adds a new person and all images found in the provided directory.
     *
     * @param firstName     person's first name
     * @param lastName      person's last name
     * @param directoryPath directory containing the person's images
     * @return the created {@link Person}
     * @throws IOException if the directory is invalid or no readable images are found
     */
    public Person addPersonWithFolder(String firstName, String lastName, String directoryPath) throws IOException {
        if (firstName == null || firstName.isEmpty() || lastName == null || lastName.isEmpty()) {
            throw new IOException("Firstname and lastname are required.");
        }

        File       dir   = new File(directoryPath);
        List<File> files = listImageFiles(dir);
        if (files.isEmpty()) {
            throw new IOException("No images found in: " + directoryPath);
        }

        int    newId = people.stream().mapToInt(Person::getId).max().orElse(-1) + 1;
        Person p     = new Person(newId, capitalize(firstName), capitalize(lastName), dir.getAbsolutePath());
        people.add(p);

        int added = 0;
        for (File f : files) {
            Image img = readImageFile(f, p.getId());
            if (img != null) { images.add(img); added++; }
        }

        if (added == 0) {
            people.remove(p);
            throw new IOException("No readable images found in: " + directoryPath);
        }
        return p;
    }

    /**
     * Adds a new person and the specified image files.
     *
     * @param firstName  person's first name
     * @param lastName   person's last name
     * @param imageFiles list of image files to add for this person
     * @return the created {@link Person}
     * @throws IOException if no readable images are found
     */
    public Person addPersonWithImages(String firstName, String lastName, List<File> imageFiles) throws IOException {
        if (firstName == null || firstName.isEmpty() || lastName == null || lastName.isEmpty()) {
            throw new IOException("Firstname and lastname are required.");
        }
        if (imageFiles == null || imageFiles.isEmpty()) {
            throw new IOException("At least one image file is required.");
        }

        int    newId        = people.stream().mapToInt(Person::getId).max().orElse(-1) + 1;
        String referenceDir = imageFiles.get(0).getParent() != null
                ? imageFiles.get(0).getParent()
                : System.getProperty("user.dir");
        Person p = new Person(newId, capitalize(firstName), capitalize(lastName), referenceDir);
        people.add(p);

        int added = 0;
        for (File f : imageFiles) {
            Image img = readImageFile(f, p.getId());
            if (img != null) { images.add(img); added++; }
        }

        if (added == 0) {
            people.remove(p);
            throw new IOException("No readable images found in the provided files.");
        }
        return p;
    }

    /** Private constructor used by {@link #splitStratified}. */
    private DataSet(List<Person> people, List<Image> images) {
        this.people = new ArrayList<>(people);
        this.images = new ArrayList<>(images);
    }

    // ── Public API — 3-way split ───────────────────────────────────

    /**
     * Splits this dataset into [train, val, test] with a stratified per-person
     * image split (every person appears in all three sets).
     *
     * @param trainRatio fraction for training (e.g. 0.70)
     * @param valRatio   fraction for validation (e.g. 0.15)
     * @param seed       random seed for reproducibility
     * @return array [0]=train, [1]=val, [2]=test
     */
    public DataSet[] splitStratified(double trainRatio, double valRatio, long seed) {
        if (trainRatio + valRatio >= 1.0)
            throw new IllegalArgumentException("trainRatio + valRatio must be < 1.0");

        List<Image> trainImages = new ArrayList<>();
        List<Image> valImages   = new ArrayList<>();
        List<Image> testImages  = new ArrayList<>();
        Random rng = new Random(seed);

        for (Person p : people) {
            int pid = p.getId();
            List<Image> personImages = new ArrayList<>();
            for (Image img : images)
                if (img.getId() == pid) personImages.add(img);

            Collections.shuffle(personImages, rng);

            int n      = personImages.size();
            int nTrain = Math.max(1, (int) Math.round(n * trainRatio));
            int nVal   = Math.max(1, (int) Math.round(n * valRatio));
            if (nTrain + nVal >= n) nVal = Math.max(0, n - nTrain - 1);

            trainImages.addAll(personImages.subList(0,             nTrain));
            valImages  .addAll(personImages.subList(nTrain,        nTrain + nVal));
            testImages .addAll(personImages.subList(nTrain + nVal, n));
        }

        System.out.printf("Split: train=%d  val=%d  test=%d%n",
                trainImages.size(), valImages.size(), testImages.size());

        return new DataSet[]{
            new DataSet(people, trainImages),
            new DataSet(people, valImages),
            new DataSet(people, testImages)
        };
    }

    @Override
    public String toString() {
        return "DataSet{people=" + people.size() + ", images=" + images.size() + "}";
    }

    // ── Private helpers ────────────────────────────────────────────

    /**
     * Capitalises the first character of a string and lowercases the rest.
     *
     * @param s the string to capitalise
     * @return capitalised string, or the original value if null/empty
     */
    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase();
    }

    /**
     * Returns {@code true} if the file has a recognised image extension.
     */
    private static boolean isImageFile(File f) {
        String name = f.getName().toLowerCase();
        return name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png");
    }

    /**
     * Recursively lists all image files in {@code dir}, sorted alphabetically.
     *
     * @param dir root directory to scan
     * @return sorted list of image files
     * @throws IOException if {@code dir} does not exist or is not a directory
     */
    private static List<File> listImageFiles(File dir) throws IOException {
        if (!dir.exists() || !dir.isDirectory()) {
            throw new IOException("Directory not found: " + dir.getPath());
        }
        List<File> files = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(dir.toPath())) {
            paths.filter(Files::isRegularFile)
                 .map(Path::toFile)
                 .filter(DataSet::isImageFile)
                 .forEach(files::add);
        }
        files.sort(Comparator.comparing(File::getName));
        return files;
    }

    /**
     * Reads an image file and returns it as an {@link Image}, or {@code null} if unreadable.
     *
     * @param f        image file to read
     * @param personId id to assign to the resulting {@link Image}
     * @return parsed {@link Image}, or {@code null} on failure
     * @throws IOException if the file cannot be opened
     */
    private static final int LOAD_SIZE = 64;

    private static Image readImageFile(File f, int personId) throws IOException {
        BufferedImage bImg = ImageIO.read(f);
        if (bImg == null) {
            System.err.println("Unreadable image, skipped: " + f.getName());
            return null;
        }
        // Resize to 64×64 grayscale immediately — avoids storing full-resolution
        // color pixels in memory (FaceRecognizer would do this anyway at train time).
        BufferedImage small = new BufferedImage(LOAD_SIZE, LOAD_SIZE, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = small.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(bImg, 0, 0, LOAD_SIZE, LOAD_SIZE, null);
        g.dispose();

        double[][] pixels = new double[LOAD_SIZE][LOAD_SIZE];
        for (int row = 0; row < LOAD_SIZE; row++)
            for (int col = 0; col < LOAD_SIZE; col++)
                pixels[row][col] = small.getRaster().getSample(col, row, 0);
        return new Image(personId, LOAD_SIZE, LOAD_SIZE, pixels);
    }
}