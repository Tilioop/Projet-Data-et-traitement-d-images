package tools;

import app.Image;

public class ImageTools {

    // Converts RGB-encoded pixel values (r<<16 | g<<8 | b) to grayscale luminance
    public static Image convertGray(Image img) {
        double[][] src = img.getPixel();
        int h = img.getHeight();
        int w = img.getWidth();
        double[][] gray = new double[h][w];

        for (int i = 0; i < h; i++) {
            for (int j = 0; j < w; j++) {
                int rgb = (int) src[i][j];
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8)  & 0xFF;
                int b =  rgb        & 0xFF;
                gray[i][j] = 0.299 * r + 0.587 * g + 0.114 * b;
            }
        }
        return new Image(img.getId(), w, h, gray);
    }

    // Nearest-neighbor resize to size x size
    public static Image resize(Image img, int size) {
        double[][] src = img.getPixel();
        int srcH = img.getHeight();
        int srcW = img.getWidth();
        double[][] resized = new double[size][size];

        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                int srcI = (int) Math.floor((double) i * srcH / size);
                int srcJ = (int) Math.floor((double) j * srcW / size);
                resized[i][j] = src[srcI][srcJ];
            }
        }
        return new Image(img.getId(), size, size, resized);
    }

    // Flattens the 2D pixel array into a 1D vector (row-major)
    public static double[] vectorize(Image img) {
        double[][] pixel = img.getPixel();
        int h = img.getHeight();
        int w = img.getWidth();
        double[] vector = new double[h * w];

        for (int i = 0; i < h; i++) {
            for (int j = 0; j < w; j++) {
                vector[i * w + j] = pixel[i][j];
            }
        }
        return vector;
    }

    // Reconstructs a square Image from a 1D vector (assumes vector.length = size*size)
    public static Image matrix(double[] vector) {
        int size = (int) Math.sqrt(vector.length);
        double[][] pixel = new double[size][size];

        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                pixel[i][j] = vector[i * size + j];
            }
        }
        return new Image(0, size, size, pixel);
    }
}
