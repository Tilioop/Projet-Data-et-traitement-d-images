package app;

import tools.ImageTools;
import tools.MathsTools;
import java.util.List;

public class FaceRecognizer {

    private DataSet dataset;
    private double threshold;

    private double[][] trainingProjections;
    private Person[] trainingLabels;

    public FaceRecognizer(DataSet dataset, double threshold) {
        this.dataset = dataset;
        this.threshold = threshold;
    }

    public double getThreshold() {
        return threshold;
    }

    public DataSet getDataSet() {
        return dataset;
    }

    
    public void train() {
        List<Image> images = dataset.getImages();
        List<Person> people = dataset.getPeople();
        int n = images.size();

        // Vectorize all training images
        double[][] matrix = new double[n][];
        for (int i = 0; i < n; i++) {
            Image gray = ImageTools.convertGray(images.get(i));
            matrix[i] = ImageTools.vectorize(gray);
        }

        // Compute and store mean face + eigenfaces in dataset
        double[] mean = MathsTools.calculateMeanFace(matrix);
        dataset.setMeanFace(mean);

        double[][] centered = MathsTools.centerData(matrix, mean);
        double[][] cov = MathsTools.calculateCov(centered);
        double[][] eigenFaces = MathsTools.calculateEigenFaces(cov);
        dataset.setEigenFaces(eigenFaces);

        // Project each training image and store its label
        trainingProjections = new double[n][];
        trainingLabels = new Person[n];
        for (int i = 0; i < n; i++) {
            trainingProjections[i] = MathsTools.project(centered[i], eigenFaces);
            // Images and people are assumed to be loaded in matching order
            trainingLabels[i] = people.get(i % people.size());
        }
    }

    public Person identifyPerson(Image img) {
        double[] mean = dataset.getMeanFace();
        double[][] eigenFaces = dataset.getEigenFaces();

        // Preprocess and center the input image
        double[] vector = ImageTools.vectorize(ImageTools.convertGray(img));
        double[] centered = new double[vector.length];
        for (int i = 0; i < vector.length; i++) {
            centered[i] = vector[i] - mean[i];
        }

        // Project onto eigenface space
        double[] projection = MathsTools.project(centered, eigenFaces);

        // Find nearest neighbour among training projections
        double minDist = Double.MAX_VALUE;
        Person best = null;
        for (int i = 0; i < trainingProjections.length; i++) {
            double dist = MathsTools.calculateDistance(projection, trainingProjections[i]);
            if (dist < minDist) {
                minDist = dist;
                best = trainingLabels[i];
            }
        }

        return minDist <= threshold ? best : null;
    }
}
