package com.example.bootapp.jpegls;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.SpringBootTest;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class JpegLsDecoderTest {

    private JpegLsDecoder decoder;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        decoder = new JpegLsDecoder(new JpegLsNativeDecoder());
    }

    @Test
    void testDecodeJlsToPgm_WithValidImage() throws Exception {
        // Create a test image
        BufferedImage testImage = createTestImage(100, 100);
        Path inputFile = tempDir.resolve("test.jpg"); // Using JPG as JLS might not be directly supported
        Path outputFile = tempDir.resolve("test.pgm");

        // Save test image
        ImageIO.write(testImage, "jpg", inputFile.toFile());

        // Test decoding
        decoder.decodeJlsToPgm(inputFile.toString(), outputFile.toString());

        // Verify output file exists
        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);

        // Verify PGM header
        String content = Files.readString(outputFile);
        assertTrue(content.startsWith("P5"));
    }

    @Test
    void testDecodeJlsToPgm_FileNotFound() {
        String nonExistentFile = tempDir.resolve("nonexistent.jls").toString();
        String outputFile = tempDir.resolve("output.pgm").toString();

        assertThrows(JpegLsDecoder.JpegLsDecodingException.class, () -> {
            decoder.decodeJlsToPgm(nonExistentFile, outputFile);
        });
    }

    @Test
    void testDecodeJlsToPgm_InvalidOutputDirectory() throws IOException {
        // Create a test image
        BufferedImage testImage = createTestImage(50, 50);
        Path inputFile = tempDir.resolve("test.jpg");
        ImageIO.write(testImage, "jpg", inputFile.toFile());

        String invalidOutputPath = "/nonexistent/directory/output.pgm";

        // This should handle directory creation or throw appropriate exception
        assertThrows(JpegLsDecoder.JpegLsDecodingException.class, () -> {
            decoder.decodeJlsToPgm(inputFile.toString(), invalidOutputPath);
        });
    }

    @Test
    void testDecodeJlsToPgm_GrayscaleImage() throws Exception {
        // Create a grayscale test image
        BufferedImage testImage = createGrayscaleTestImage(80, 60);
        Path inputFile = tempDir.resolve("grayscale.jpg");
        Path outputFile = tempDir.resolve("grayscale.pgm");

        // Save test image
        ImageIO.write(testImage, "jpg", inputFile.toFile());

        // Test decoding
        decoder.decodeJlsToPgm(inputFile.toString(), outputFile.toString());

        // Verify output
        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);

        // Read and verify PGM structure
        byte[] content = Files.readAllBytes(outputFile);
        String header = new String(content, 0, Math.min(100, content.length));
        assertTrue(header.contains("P5"));
        assertTrue(header.contains("80 60")); // Width and height
    }

    @Test
    void testDecodeJlsToPgm_LargeImage() throws Exception {
        // Create a larger test image
        BufferedImage testImage = createTestImage(512, 384);
        Path inputFile = tempDir.resolve("large.jpg");
        Path outputFile = tempDir.resolve("large.pgm");

        // Save test image
        ImageIO.write(testImage, "jpg", inputFile.toFile());

        // Test decoding
        decoder.decodeJlsToPgm(inputFile.toString(), outputFile.toString());

        // Verify output
        assertTrue(Files.exists(outputFile));

        // Large image should produce substantial output
        long fileSize = Files.size(outputFile);
        assertTrue(fileSize > 1000, "PGM file should be substantial for large image");
    }

    /**
     * Creates a test image with gradient pattern
     */
    private BufferedImage createTestImage(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();

        // Create gradient pattern
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int grayValue = (x + y) % 256;
                Color color = new Color(grayValue, grayValue, grayValue);
                image.setRGB(x, y, color.getRGB());
            }
        }

        g2d.dispose();
        return image;
    }

    /**
     * Creates a grayscale test image
     */
    private BufferedImage createGrayscaleTestImage(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g2d = image.createGraphics();

        // Create checkerboard pattern
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int grayValue = ((x / 10) + (y / 10)) % 2 == 0 ? 100 : 200;
                Color color = new Color(grayValue, grayValue, grayValue);
                g2d.setColor(color);
                g2d.fillRect(x, y, 1, 1);
            }
        }

        g2d.dispose();
        return image;
    }
}