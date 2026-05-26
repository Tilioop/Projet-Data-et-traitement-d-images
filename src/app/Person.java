package app;

public class Person {

    private int id;
    private String firstname;
    private String lastname;
    private String pathFolder;

    public Person(int id, String firstname, String lastname, String pathFolder) {
        this.id = id;
        this.firstname = firstname;
        this.lastname = lastname;
        this.pathFolder = pathFolder;
    }

    public int getId() {
        return id;
    }

    public String getFirstName() {
        return firstname;
    }

    public String getLastName() {
        return lastname;
    }

    public String getPath() {
        return pathFolder;
    }

    @Override
    public String toString() {
        return "id=" + id + ", firstname=" + firstname + ", lastname=" + lastname + ", pathFolder=" + pathFolder;
    }
}
