package tools;

import app.Image;

/**
 * Utility class providing stateless image-processing operations used by the Eigenfaces pipeline.
 *
 * <p>All methods are {@code static} and operate on {@link Image} objects whose
 * pixel data is stored as a 2-D {@code double[][]} array.  Pixel values are
 * either packed RGB integers ({@code r<<16 | g<<8 | b}) or floating-point
 * luminance values depending on the processing stage.
 *
 * <p>This class is not meant to be instantiated.
 */
public class ImageTools {

    /** Prevents instantiation of this utility class. */
    private ImageTools() {}

    /**
     * Converts a colour image to grayscale using the ITU-R BT.601 luminance
     * formula: {@code Y = 0.299·R + 0.587·G + 0.114·B}.
     *
     * <p>The source image must store each pixel as a packed RGB integer in the
     * form {@code (r << 16) | (g << 8) | b}.  The returned image stores the
     * computed luminance value (in {@code [0.0, 255.0]}) at each pixel position.
     *
     * @param img the source colour image with packed-RGB pixel values
     * @return a new {@link Image} of the same dimensions containing luminance values
     */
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

    /**
     * Resizes an image to a square of {@code size × size} pixels using
     * nearest-neighbour interpolation.
     *
     * <p>Each output pixel is mapped back to the nearest source pixel via floor
     * rounding.  This is fast and sufficient for the PCA pipeline where precise
     * sub-pixel accuracy is not required.
     *
     * @param img  the source image to resize (any dimensions)
     * @param size the target width and height in pixels
     * @return a new square {@link Image} with the given {@code size}
     */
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

    /**
     * Flattens the 2-D pixel array of an image into a 1-D vector in row-major
     * order.
     *
     * <p>Given an image of height {@code h} and width {@code w}, pixel
     * {@code (i, j)} maps to index {@code i * w + j} in the returned array.
     * The resulting vector has length {@code h * w}.
     *
     * @param img the image to flatten (any dimensions)
     * @return a {@code double[]} of length {@code height × width} containing
     *         the pixel values in row-major order
     */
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

    /**
     * Reconstructs a square {@link Image} from a 1-D pixel vector.
     *
     * <p>The side length is inferred as {@code (int) Math.sqrt(vector.length)},
     * so the vector length must be a perfect square.  Values are placed back
     * into the 2-D array in row-major order, reversing {@link #vectorize(Image)}.
     *
     * @param vector a flat pixel array whose length must be a perfect square
     * @return a new square {@link Image} with id {@code 0} reconstructed from
     *         the given vector
     */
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
