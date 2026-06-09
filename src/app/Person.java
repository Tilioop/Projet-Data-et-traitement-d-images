package app;

/**
 * Represents an individual whose face images are stored in the dataset.
 *
 * <p>Each person is assigned a unique integer {@code id} when first encountered during
 * dataset loading. That id is embedded in every {@link Image} belonging to this person,
 * allowing the recognizer to resolve a match back to a named individual.
 *
 * <p>The {@code pathFolder} field records the root directory from which the person's
 * images were loaded; it is used when displaying results in the UI.
 */
public class Person {

    // ── Fields ─────────────────────────────────────────────────────

    private final int    id;
    private final String firstname;
    private final String lastname;
    private final String pathFolder;

    // ── Constructor ────────────────────────────────────────────────

    /**
     * Constructs a Person with all fields.
     *
     * @param id         unique identifier within the dataset
     * @param firstname  first name (expected to be capitalised)
     * @param lastname   last name (expected to be capitalised)
     * @param pathFolder root directory where this person's images reside
     */
    public Person(int id, String firstname, String lastname, String pathFolder) {
        this.id         = id;
        this.firstname  = firstname;
        this.lastname   = lastname;
        this.pathFolder = pathFolder;
    }

    // ── Accessors ──────────────────────────────────────────────────

    public int    getId()        { return id; }
    public String getFirstName() { return firstname; }
    public String getLastName()  { return lastname; }
    public String getPath()      { return pathFolder; }

    @Override
    public String toString() {
        return "id=" + id + ", firstname=" + firstname + ", lastname=" + lastname + ", pathFolder=" + pathFolder;
    }
}