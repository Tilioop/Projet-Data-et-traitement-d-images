package app;

public class Image {

    private int id;
    private int width;
    private int height;
    private double[][] pixel;

    public Image(int id, int width, int height, double[][] pixel) {
        this.id = id;
        this.width = width;
        this.height = height;
        this.pixel = pixel;
    }

    public int getId() {
        return id;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public double[][] getPixel() {
        return pixel;
    }

    public double getSize() {
        return width * height;
    }

    @Override
    public String toString() {
        return "id=" + id + ", width=" + width + ", height=" + height + ", size=" + getSize() ;
    }
}
