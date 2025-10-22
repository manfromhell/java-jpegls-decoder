package com.example.bootapp.jpegls;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.SpringBootTest;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class JpegLsEncoderTest {

    private JpegLsEncoder encoder;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        encoder = new JpegLsEncoder(new JpegLsNativeEncoder());
    }

    @Test
    void testEncodePgmToJls_ValidPgmFile() throws Exception {
        // Create test PGM file
        Path pgmFile = createTestPgmFile(tempDir, "test.pgm", 64, 64, 255, false);
        Path outputFile = tempDir.resolve("test.jls");

        // Encode to JPEG-LS
        encoder.encodePgmToJls(pgmFile.toString(), outputFile.toString());

        // Verify output file exists and has content
        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);
    }

    @Test
    void testEncodePgmToJls_16BitPgmFile() throws Exception {
        // Create test 16-bit PGM file
        Path pgmFile = createTestPgmFile(tempDir, "test16.pgm", 32, 32, 65535, true);
        Path outputFile = tempDir.resolve("test16.jls");

        // Encode to JPEG-LS
        encoder.encodePgmToJls(pgmFile.toString(), outputFile.toString());

        // Verify output file exists and has content
        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);
    }

    @Test
    void testEncodePgmToJls_AutoGenerateOutputPath() throws Exception {
        // Create test PGM file
        Path pgmFile = createTestPgmFile(tempDir, "autotest.pgm", 32, 32, 255, false);

        // Auto-generate output path
        String expectedOutputPath = pgmFile.toString().replaceAll("\\.[^.]*$", "") + ".jls";

        // Encode with auto-generated output path
        encoder.encodePgmToJls(pgmFile.toString(), expectedOutputPath);

        // Verify file exists
        assertTrue(Files.exists(Paths.get(expectedOutputPath)));
    }

    @Test
    void testEncodePgmToJls_NonExistentFile() {
        String nonExistentFile = tempDir.resolve("nonexistent.pgm").toString();
        String outputFile = tempDir.resolve("output.jls").toString();

        // Should throw exception for non-existent file
        assertThrows(JpegLsEncoder.JpegLsEncodingException.class,
                    () -> encoder.encodePgmToJls(nonExistentFile, outputFile));
    }

    @Test
    void testEncodePgmToJls_InvalidPgmFormat() throws Exception {
        // Create invalid PGM file (wrong magic number)
        Path invalidPgmFile = tempDir.resolve("invalid.pgm");
        Files.write(invalidPgmFile, "P3\n32 32\n255\n".getBytes());

        String outputFile = tempDir.resolve("output.jls").toString();

        // Should throw exception for invalid format
        assertThrows(JpegLsEncoder.JpegLsEncodingException.class,
                    () -> encoder.encodePgmToJls(invalidPgmFile.toString(), outputFile));
    }

    @Test
    void testEncodeImageToJls_PngFile() throws Exception {
        // Create test PNG file
        Path pngFile = createTestImageFile(tempDir, "test.png", "PNG");
        Path outputFile = tempDir.resolve("test.jls");

        // Encode to JPEG-LS
        encoder.encodeImageToJls(pngFile.toString(), outputFile.toString());

        // Verify output file exists and has content
        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);
    }

    @Test
    void testEncodeImageToJls_JpegFile() throws Exception {
        // Create test JPEG file
        Path jpegFile = createTestImageFile(tempDir, "test.jpg", "JPEG");
        Path outputFile = tempDir.resolve("test.jls");

        // Encode to JPEG-LS
        encoder.encodeImageToJls(jpegFile.toString(), outputFile.toString());

        // Verify output file exists and has content
        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);
    }

    @Test
    void testEncodeImageToJls_PgmFile() throws Exception {
        // Create test PGM file
        Path pgmFile = createTestPgmFile(tempDir, "test.pgm", 48, 48, 255, false);
        Path outputFile = tempDir.resolve("test.jls");

        // Encode to JPEG-LS
        encoder.encodeImageToJls(pgmFile.toString(), outputFile.toString());

        // Verify output file exists and has content
        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);
    }

    @Test
    void testEncodeImageToJls_UnsupportedFormat() throws Exception {
        // Create a text file with image extension
        Path fakeImageFile = tempDir.resolve("fake.png");
        Files.write(fakeImageFile, "This is not an image".getBytes());

        String outputFile = tempDir.resolve("output.jls").toString();

        // Should throw exception for unsupported/invalid format
        assertThrows(JpegLsEncoder.JpegLsEncodingException.class,
                    () -> encoder.encodeImageToJls(fakeImageFile.toString(), outputFile));
    }

    @Test
    void testPgmImageCreation() throws Exception {
        // Test PgmImage data structure creation
        byte[] pixels = new byte[]{100, (byte) 150, (byte) 200, (byte) 255};
        JpegLsEncoder.PgmImage pgmImage = new JpegLsEncoder.PgmImage(
                2, 2, 8, 255, pixels);

        assertEquals(2, pgmImage.width);
        assertEquals(2, pgmImage.height);
        assertEquals(8, pgmImage.bitsPerSample);
        assertEquals(255, pgmImage.maxValue);
        assertArrayEquals(pixels, pgmImage.pixels);
    }

    @Test
    void testEncodeImageToJls_ColorToGrayscaleConversion() throws Exception {
        // Create color image
        BufferedImage colorImage = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = colorImage.createGraphics();
        g.setColor(Color.RED);
        g.fillRect(0, 0, 16, 32);
        g.setColor(Color.GREEN);
        g.fillRect(16, 0, 16, 32);
        g.dispose();

        // Save as PNG
        Path colorPngFile = tempDir.resolve("color.png");
        ImageIO.write(colorImage, "PNG", colorPngFile.toFile());

        // Encode to JPEG-LS
        Path outputFile = tempDir.resolve("color.jls");
        encoder.encodeImageToJls(colorPngFile.toString(), outputFile.toString());

        // Verify output file exists and has content
        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);
    }

    @Test
    void testEncodeImageToJls_OutputDirectoryCreation() throws Exception {
        // Create test image
        Path imageFile = createTestImageFile(tempDir, "test.png", "PNG");

        // Output to nested directory that doesn't exist
        Path nestedDir = tempDir.resolve("nested").resolve("output");
        Path outputFile = nestedDir.resolve("test.jls");

        // Encode to JPEG-LS
        encoder.encodeImageToJls(imageFile.toString(), outputFile.toString());

        // Verify nested directory was created and output file exists
        assertTrue(Files.exists(nestedDir));
        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);
    }

    /**
     * Helper method to create a test PGM file
     */
    private Path createTestPgmFile(Path tempDir, String filename, int width, int height,
                                  int maxValue, boolean is16Bit) throws IOException {
        Path pgmFile = tempDir.resolve(filename);

        try (FileOutputStream fos = new FileOutputStream(pgmFile.toFile());
             PrintWriter writer = new PrintWriter(fos)) {

            // Write PGM header
            writer.println("P5");
            writer.println("# Test PGM file");
            writer.println(width + " " + height);
            writer.println(maxValue);
            writer.flush();

            // Write pixel data
            if (is16Bit) {
                // 16-bit grayscale data
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        int value = (x + y) * 257; // Scale to 16-bit
                        if (value > maxValue) value = maxValue;
                        fos.write((value >> 8) & 0xFF); // High byte
                        fos.write(value & 0xFF);        // Low byte
                    }
                }
            } else {
                // 8-bit grayscale data
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        int value = (x + y) % 256;
                        fos.write(value);
                    }
                }
            }
        }

        return pgmFile;
    }

    /**
     * Helper method to create a test image file
     */
    private Path createTestImageFile(Path tempDir, String filename, String format) throws IOException {
        Path imageFile = tempDir.resolve(filename);

        // Create test image with gradient pattern
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_BYTE_GRAY);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                int value = (x + y) % 256;
                int rgb = (value << 16) | (value << 8) | value;
                image.setRGB(x, y, rgb);
            }
        }

        ImageIO.write(image, format, imageFile.toFile());
        return imageFile;
    }
}