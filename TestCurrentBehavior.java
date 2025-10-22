import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriter;
import java.util.Iterator;

public class TestCurrentBehavior {
    public static void main(String[] args) {
        System.out.println("Available ImageIO Readers:");
        String[] readerFormats = ImageIO.getReaderFormatNames();
        for (String format : readerFormats) {
            System.out.println("  " + format);
        }

        System.out.println("\nAvailable ImageIO Writers:");
        String[] writerFormats = ImageIO.getWriterFormatNames();
        for (String format : writerFormats) {
            System.out.println("  " + format);
        }

        System.out.println("\nTesting PGM reader:");
        Iterator<ImageReader> pnmReaders = ImageIO.getImageReadersByFormatName("PNM");
        if (pnmReaders.hasNext()) {
            ImageReader reader = pnmReaders.next();
            System.out.println("  Found PNM reader: " + reader.getClass().getSimpleName());
        } else {
            System.out.println("  No PNM reader found");
        }

        System.out.println("\nTesting JPEG-LS writers:");
        String[] testFormats = {"JPEG-LS", "jpeg-ls", "jpegls", "JPEG"};
        for (String format : testFormats) {
            Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName(format);
            if (writers.hasNext()) {
                ImageWriter writer = writers.next();
                System.out.println("  Found " + format + " writer: " + writer.getClass().getSimpleName());

                // Check compression types
                try {
                    String[] compressionTypes = writer.getDefaultWriteParam().getCompressionTypes();
                    if (compressionTypes != null) {
                        System.out.println("    Compression types: " + java.util.Arrays.toString(compressionTypes));
                    }
                } catch (Exception e) {
                    System.out.println("    No compression types available: " + e.getMessage());
                }
                writer.dispose();
            } else {
                System.out.println("  No " + format + " writer found");
            }
        }
    }
}