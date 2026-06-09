package tools;

import app.Image;

/**
 * Utility class providing stateless image-processing operations used by the Eigenfaces pipeline.
 *
 * <p>All methods are {@code static} and operate on {@link Image} objects whose pixel data is
 * stored as a 2-D {@code double[][]} array. Pixel values are either packed RGB integers
 * ({@code r<<16 | g<<8 | b}) or floating-point luminance values depending on the stage.
 *
 * <p>This class is not meant to be instantiated.
 */
public class ImageTools {

    // ── Constants ─────────────────────────────────────────────────

    private static final double LUMA_R = 0.299;
    private static final double LUMA_G = 0.587;
    private static final double LUMA_B = 0.114;

    private ImageTools() {}

    // ── Public API ─────────────────────────────────────────────────

    /**
     * Converts a colour image to grayscale using the ITU-R BT.601 luminance formula:
     * {@code Y = 0.299·R + 0.587·G + 0.114·B}.
     *
     * <p>Source pixels must be packed RGB integers {@code (r << 16) | (g << 8) | b}.
     * The returned image stores luminance values in {@code [0.0, 255.0]}.
     *
     * @param img source colour image with packed-RGB pixel values
     * @return new {@link Image} of the same dimensions containing luminance values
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
                int g = (rgb >>  8) & 0xFF;
                int b =  rgb        & 0xFF;
                gray[i][j] = LUMA_R * r + LUMA_G * g + LUMA_B * b;
            }
        }
        return new Image(img.getId(), w, h, gray);
    }

    /**
     * Resizes an image to a square of {@code size × size} pixels using
     * nearest-neighbour interpolation.
     *
     * @param img  source image to resize (any dimensions)
     * @param size target width and height in pixels
     * @return new square {@link Image} with the given {@code size}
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
     * Flattens the 2-D pixel array of an image into a 1-D vector in row-major order.
     *
     * <p>Pixel {@code (i, j)} maps to index {@code i * w + j}. The resulting vector
     * has length {@code height × width}.
     *
     * @param img image to flatten (any dimensions)
     * @return {@code double[]} of length {@code height × width} in row-major order
     */
    public static double[] vectorize(Image img) {
        double[][] pixel = img.getPixel();
        int h = img.getHeight();
        int w = img.getWidth();
        double[] vector = new double[h * w];

        for (int i = 0; i < h; i++)
            for (int j = 0; j < w; j++)
                vector[i * w + j] = pixel[i][j];

        return vector;
    }

    /**
     * Reconstructs a square {@link Image} from a 1-D pixel vector.
     *
     * <p>The side length is inferred as {@code (int) Math.sqrt(vector.length)};
     * the vector length must therefore be a perfect square. Reverses {@link #vectorize}.
     *
     * @param vector flat pixel array whose length must be a perfect square
     * @return new square {@link Image} with id {@code 0} reconstructed from the vector
     */
    public static Image matrix(double[] vector) {
        int size = (int) Math.sqrt(vector.length);
        double[][] pixel = new double[size][size];

        for (int i = 0; i < size; i++)
            for (int j = 0; j < size; j++)
                pixel[i][j] = vector[i * size + j];

        return new Image(0, size, size, pixel);
    }
}