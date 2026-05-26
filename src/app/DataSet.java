package app;

import java.util.List;
import java.util.ArrayList;

public class DataSet {

    private double[][] eigenFaces;
    private double[] meanFace;
    private List<Image> images;
    private List<Person> people;

    public DataSet() {
        this.images = new ArrayList<>();
        this.people = new ArrayList<>();
    }

    public double[][] getEigenFaces() {
        return eigenFaces;
    }

    public void setEigenFaces(double[][] eigenFaces) {
        this.eigenFaces = eigenFaces;
    }

    public double[] getMeanFace() {
        return meanFace;
    }

    public void setMeanFace(double[] meanFace) {
        this.meanFace = meanFace;
    }

    public List<Image> getImages() {
        return images;
    }

    public void addImage(Image image) {
        images.add(image);
    }

    public List<Person> getPeople() {
        return people;
    }

    public void addPerson(Person person) {
        people.add(person);
    }

    @Override
    public String toString() {
        return "DataSet{people=" + people.size() + ", images=" + images.size() + "}";
    }
}
