package app;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class DataSet {

    private double[][] eigenFaces;
    private double[]   meanFace;
    private List<Image>  images;
    private List<Person> people;

    // ──────────────────────────────────────────────────────────────
    //  Constructeur principal
    //  Format attendu : prénom_nom_XXXX.jpg  (ex: Franck_Bazoge_0001.jpg)
    // ──────────────────────────────────────────────────────────────

    public DataSet(String sPath) throws IOException {
        this.images = new ArrayList<>();
        this.people = new ArrayList<>();

        File dir = new File(sPath);
        if (!dir.exists() || !dir.isDirectory())
            throw new IOException("Dossier introuvable : " + sPath);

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

        Arrays.sort(files, Comparator.comparing(File::getName));

        // Map prénom+nom → Person (id auto-incrémenté, une Person par identité)
        Map<String, Person> personMap = new LinkedHashMap<>();
        int personIdCounter = 0;

        for (File f : files) {
            // ── Parsing du nom : prénom_nom_XXXX.ext ─────────────────
            String baseName = f.getName().replaceAll("\\.[^.]+$", ""); // sans extension
            String[] parts  = baseName.split("_");
            if (parts.length < 3) {
                System.err.println("Nom de fichier non reconnu, ignoré : " + f.getName());
                continue;
            }
            // Les deux premières parties = prénom + nom, le reste = numéro
            String firstname = capitalize(parts[0]);
            String lastname  = capitalize(parts[1]);
            String key       = firstname + "_" + lastname;

            // ── Création/récupération de la Person ────────────────────
            if (!personMap.containsKey(key)) {
                Person p = new Person(personIdCounter++, firstname, lastname, sPath);
                personMap.put(key, p);
                this.people.add(p);
            }
            Person person = personMap.get(key);

            // ── Chargement de l'image ─────────────────────────────────
            BufferedImage bImg = ImageIO.read(f);
            if (bImg == null) {
                System.err.println("Image illisible, ignorée : " + f.getName());
                continue;
            }

            int w = bImg.getWidth(), h = bImg.getHeight();
            double[][] pixels = new double[h][w];
            for (int row = 0; row < h; row++)
                for (int col = 0; col < w; col++)
                    pixels[row][col] = bImg.getRGB(col, row);

            this.images.add(new Image(person.getId(), w, h, pixels));
        }

        System.out.printf("DataSet chargé : %d images, %d personnes identifiées.%n",
                images.size(), people.size());
    }

    /** Constructeur par défaut → Tests/ImagesTest1 */
    public DataSet() throws IOException {
        this("Tets/ImagesTest1");
    }

    // ──────────────────────────────────────────────────────────────

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase();
    }

    // ── Getters / setters ─────────────────────────────────────────

    public double[][] getEigenFaces()            { return eigenFaces; }
    public void       setEigenFaces(double[][] e){ this.eigenFaces = e; }

    public double[]   getMeanFace()              { return meanFace; }
    public void       setMeanFace(double[] m)    { this.meanFace = m; }

    public List<Image>  getImages()              { return images; }
    public void         addImage(Image img)      { images.add(img); }

    public List<Person> getPeople()              { return people; }
    public void         addPerson(Person p)      { people.add(p); }

    @Override
    public String toString() {
        return "DataSet{people=" + people.size() + ", images=" + images.size() + "}";
    }
}