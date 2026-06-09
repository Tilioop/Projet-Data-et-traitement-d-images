package app;

/**
 * Represents a single image as a 2-D array of pixel values.
 *
 * <p>Pixel values are context-dependent:
 * <ul>
 *   <li>Raw images loaded from disk store packed RGB integers {@code (r << 16) | (g << 8) | b}.</li>
 *   <li>After {@link tools.ImageTools#convertGray} the values are luminance levels in {@code [0.0, 255.0]}.</li>
 *   <li>After centering or PCA operations the values may be negative.</li>
 * </ul>
 *
 * <p>The {@code id} field links an image to the {@link Person} it depicts —
 * it matches {@link Person#getId()} for training images, and is {@code 0}
 * for synthetic images produced by {@link tools.ImageTools#matrix}.
 */
public class Image {

    // ── Fields ─────────────────────────────────────────────────────

    private final int        id;
    private final int        width;
    private final int        height;
    private final double[][] pixel;

    // ── Constructor ────────────────────────────────────────────────

    /**
     * Constructs an Image with the given dimensions and pixel data.
     *
     * @param id     identifier linking this image to a person (or {@code 0} if unlabelled)
     * @param width  width in pixels
     * @param height height in pixels
     * @param pixel  2-D pixel array in row-major order ({@code [height][width]})
     */
    public Image(int id, int width, int height, double[][] pixel) {
        this.id     = id;
        this.width  = width;
        this.height = height;
        this.pixel  = pixel;
    }

    // ── Accessors ──────────────────────────────────────────────────

    public int        getId()     { return id; }
    public int        getWidth()  { return width; }
    public int        getHeight() { return height; }
    public double[][] getPixel()  { return pixel; }
    public double     getSize()   { return width * height; }

    @Override
    public String toString() {
        return "id=" + id + ", width=" + width + ", height=" + height + ", size=" + getSize();
    }
}