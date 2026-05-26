package app;

import java.util.List;

import javax.imageio.ImageIO;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collection;

public class DataSet {

    private double[][] eigenFaces;
    private double[] meanFace;
    private List<BufferedImage> images;
    private List<Person> people;

    public DataSet() throws IOException {
        this.images = new ArrayList<>();
        this.people = new ArrayList<>();
        
        // modifier le sPath pour changer la source de la dataset
        String sPath = "DataSets/DataSet0/grayscale_output";
        Path path = Paths.get(sPath);
        File file = new File(sPath);
        
        String csvFile = "DataSets/DataSet0/names.csv";
        String line;
        
		for(int i=0; i< file.list().length; i++) {
				
			try {
				File imgFile = new File(path + "/" + i);
				BufferedImage image = ImageIO.read(imgFile);
				this.images.add(image);
				}
			catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
				}
			
			
			try ( BufferedReader br = new BufferedReader(new FileReader(csvFile) ) ) {
				while( ( line = br.readLine()) != null ) {
						String[] values = line.split(",");
						// le csv contient les valeurs dans cette ordre: id genre age country prenom et nom
						// on prend que l'id prenom et nom
						Person personne = new Person(Integer.parseInt(values[0]), values[-2], values[-1], sPath+"/"+i);
				}
			}
			catch (IOException e) {
				e.printStackTrace();
		    }
				
				
		}
        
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
