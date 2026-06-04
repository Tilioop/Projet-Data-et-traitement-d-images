package app;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import javax.imageio.ImageIO;

/**
 * Holds all labelled images and people that form the training corpus, along
 * with the PCA artefacts (mean face and eigenfaces) produced after training.
 *
 * <h2>File naming convention</h2>
 * <p>Images must follow the pattern {@code firstname_lastname_XXXX.jpg} (or
 * {@code .png} / {@code .jpeg}), e.g. {@code Franck_Bazoge_0001.jpg}.  The
 * first two underscore-separated tokens are parsed as first and last name; the
 * trailing token is a sequence number that is ignored.  Files that do not match
 * this pattern are skipped with a warning.
 *
 * <h2>Loading</h2>
 * <p>The constructor scans the given directory, creates one {@link Person} per
 * unique {@code firstname_lastname} pair (with an auto-incremented id), and
 * loads each image as a {@link Image} whose id matches its person's id.  Files
 * are processed in alphabetical order so that the result is reproducible across
 * runs.
 *
 * <h2>PCA artefacts</h2>
 * <p>The fields {@link #meanFace} and {@link #eigenFaces} are {@code null} until
 * {@link FaceRecognizer#train()} populates them via the setters.
 */


public class DataSet {

    private double[][] eigenFaces;
    private double[] meanFace;
    private List<Image> images;
    private List<Person> people;

    /**
     * Loads a labelled image dataset from the given directory.
     *
     * <p>Only files whose names end in {@code .jpg}, {@code .jpeg} or
     * {@code .png} (case-insensitive) are processed.  Files are sorted
     * alphabetically before loading to ensure a reproducible order.
     *
     * @param sPath path to the directory containing labelled image files
     * @throws IOException if the directory does not exist, contains no
     *                     recognisable images, or a file cannot be read
     */
    
    
    public DataSet(String sPath) throws IOException {
        this.images = new ArrayList<>();
        this.people = new ArrayList<>();

        File dir = new File(sPath);
        if (!dir.exists() || !dir.isDirectory()){
            throw new IOException("Directory not found: " + sPath);
        }

<<<<<<< HEAD
        // Tri alphabétique pour un ordre reproductible
        // Peut recuperer les images et les images dans des fichiers
        
        File[] files = Files.walk(dir.toPath())
                .filter(Files::isRegularFile)
                .map(Path::toFile)
                .filter(f -> f.getName().toLowerCase().endsWith(".jpg")  ||
                             f.getName().toLowerCase().endsWith(".jpeg") ||
                             f.getName().toLowerCase().endsWith(".png"))
                .sorted(Comparator.comparing(File::getAbsolutePath))
                .toArray(File[]::new);
        
        
        
        if (files == null || files.length == 0)
            throw new IOException("Aucune image trouvée dans : " + sPath);
=======
        // Accept jpg / jpeg / png; sort alphabetically for reproducibility
        File[] files = dir.listFiles(
        		f -> f.getName().toLowerCase().endsWith(".jpg") || 
        		f.getName().toLowerCase().endsWith(".png") || 
        		f.getName().toLowerCase().endsWith(".jpeg")
        		);
        
        // In case no image file is found 
        if (files == null || files.length == 0){
            throw new IOException("No images found in: " + sPath);
        }
>>>>>>> backend

        Arrays.sort(files, Comparator.comparing(File::getName));

        
        
        // One Person per unique firstname+lastname; id auto-incremented
        Map<String, Person> personMap = new LinkedHashMap<>();
        int personIdCounter = 0;

        for (File f : files) {
            // Parse filename: firstname_lastname_XXXX.ext
            String baseName = f.getName().replaceAll("\\.[^.]+$", "");
            String[] parts  = baseName.split("_");
            
            if (parts.length < 3) {
                System.err.println("Unrecognised filename, skipped: " + f.getName());
                continue;
            }
            
            String firstname = capitalize(parts[0]);
            String lastname  = capitalize(parts[1]);
            String key       = firstname + "_" + lastname;

            // Create the Person on first encounter, reuse afterwards
            if (!personMap.containsKey(key)) {
                Person p = new Person(personIdCounter++, firstname, lastname, sPath);
                personMap.put(key, p);
                this.people.add(p);
            }
            Person person = personMap.get(key);

            // Load the image and store packed-RGB pixel values
            BufferedImage bImg = ImageIO.read(f);
            if (bImg == null) {
                System.err.println("Unreadable image, skipped: " + f.getName());
                continue;
            }

            int w = bImg.getWidth();
            int h = bImg.getHeight();
            
            double[][] pixels = new double[h][w];
            for (int row = 0; row < h; row++){
                for (int col = 0; col < w; col++){
                    pixels[row][col] = bImg.getRGB(col, row);
                }
            }
            this.images.add(new Image(person.getId(), w, h, pixels));
        }

        System.out.printf("DataSet loaded: %d images, %d individuals.%n",
                images.size(), people.size());
    }

    /**
     * Convenience constructor that loads the default test dataset from
     * {@code Tests/ImagesTest1}.
     *
     * @throws IOException if the default directory cannot be read
     */
    public DataSet() throws IOException {
        this("Tets/ImagesTest1");
    }

    /**
     * Capitalises the first character of a string and lowercases the rest.
     *
     * @param s the string to capitalise; may be {@code null} or empty
     * @return the capitalised string, or the original value if null/empty
     */
    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase();
    }

    public double[][] getEigenFaces() { return eigenFaces; }
    public void setEigenFaces(double[][] e) { this.eigenFaces = e; }
    public double[] getMeanFace() { return meanFace; }
    public void setMeanFace(double[] m) { this.meanFace = m; }
    public List<Image> getImages() { return images; }
    public List<Person> getPeople() { return people; }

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
     * Returns a concise summary of the dataset size.
     *
     * @return formatted string representation
     */
    @Override
    
    public String toString() {
        return "DataSet{people=" + people.size() + ", images=" + images.size() + "}";
    }
}
