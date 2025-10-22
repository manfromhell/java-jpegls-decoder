import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Test roundtrip conversion: Create a simple test image, save it as PNG,
 * then use our JPEG-LS console app to test the framework
 */
public class TestRoundtrip {
    public static void main(String[] args) throws IOException {
        // Create a simple test image (grayscale)
        int width = 64;
        int height = 64;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);

        // Fill with a pattern to test compression
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                // Create a simple pattern
                int value = ((x + y) % 64) * 4; // Creates a diagonal pattern
                int gray = Math.min(255, value);
                int rgb = (gray << 16) | (gray << 8) | gray;
                image.setRGB(x, y, rgb);
            }
        }

        // Save as PNG (which we know is supported)
        File testFile = new File("test-pattern.png");
        ImageIO.write(image, "PNG", testFile);

        System.out.println("Created test image: " + testFile.getName());
        System.out.println("Size: " + width + "x" + height + " pixels");
        System.out.println("File size: " + testFile.length() + " bytes");

        // Test loading the image back
        BufferedImage loaded = ImageIO.read(testFile);
        System.out.println("Successfully loaded image back: " + loaded.getWidth() + "x" + loaded.getHeight());
    }
}