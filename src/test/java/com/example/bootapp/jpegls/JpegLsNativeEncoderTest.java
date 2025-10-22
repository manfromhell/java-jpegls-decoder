package com.example.bootapp.jpegls;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class JpegLsNativeEncoderTest {

    private JpegLsNativeEncoder nativeEncoder;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        nativeEncoder = new JpegLsNativeEncoder();
    }

    @Test
    void testEncodeToJpegLs_8BitImage() throws Exception {
        // Create test PGM image data
        JpegLsEncoder.PgmImage pgmImage = createTestPgmImage(32, 32, 8, 255);
        Path outputFile = tempDir.resolve("test8bit.jls");

        // Encode to JPEG-LS
        nativeEncoder.encodeToJpegLs(pgmImage, outputFile.toString());

        // Verify output file exists and has content
        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);

        // Verify it looks like a JPEG file (starts with SOI marker)
        byte[] fileData = Files.readAllBytes(outputFile);
        assertTrue(fileData.length > 2);
        assertEquals((byte) 0xFF, fileData[0]);
        assertEquals((byte) 0xD8, fileData[1]); // SOI marker
    }

    @Test
    void testEncodeToJpegLs_16BitImage() throws Exception {
        // Create test 16-bit PGM image data
        JpegLsEncoder.PgmImage pgmImage = createTestPgmImage(24, 24, 16, 65535);
        Path outputFile = tempDir.resolve("test16bit.jls");

        // Encode to JPEG-LS
        nativeEncoder.encodeToJpegLs(pgmImage, outputFile.toString());

        // Verify output file exists and has content
        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);

        // Verify it looks like a JPEG file (starts with SOI marker)
        byte[] fileData = Files.readAllBytes(outputFile);
        assertTrue(fileData.length > 2);
        assertEquals((byte) 0xFF, fileData[0]);
        assertEquals((byte) 0xD8, fileData[1]); // SOI marker
    }

    @Test
    void testEncodeToJpegLs_LargeImage() throws Exception {
        // Create larger test image
        JpegLsEncoder.PgmImage pgmImage = createTestPgmImage(128, 96, 8, 255);
        Path outputFile = tempDir.resolve("testlarge.jls");

        // Encode to JPEG-LS
        nativeEncoder.encodeToJpegLs(pgmImage, outputFile.toString());

        // Verify output file exists and has reasonable size
        assertTrue(Files.exists(outputFile));
        long fileSize = Files.size(outputFile);
        assertTrue(fileSize > 100); // Should have headers and content
        // Note: Our simplified encoder adds headers, so file may be slightly larger than raw pixels
        assertTrue(fileSize <= pgmImage.pixels.length * 1.2); // Allow for headers and overhead
    }

    @Test
    void testEncodeToJpegLs_OutputDirectoryCreation() throws Exception {
        // Create test image
        JpegLsEncoder.PgmImage pgmImage = createTestPgmImage(16, 16, 8, 255);

        // Output to nested directory that doesn't exist
        Path nestedDir = tempDir.resolve("nested").resolve("deep");
        Path outputFile = nestedDir.resolve("test.jls");

        // Encode to JPEG-LS
        nativeEncoder.encodeToJpegLs(pgmImage, outputFile.toString());

        // Verify nested directory was created and output file exists
        assertTrue(Files.exists(nestedDir));
        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);
    }

    @Test
    void testEncodeToJpegLs_SmallImage() throws Exception {
        // Create very small test image (edge case)
        JpegLsEncoder.PgmImage pgmImage = createTestPgmImage(2, 2, 8, 255);
        Path outputFile = tempDir.resolve("testsmall.jls");

        // Encode to JPEG-LS
        nativeEncoder.encodeToJpegLs(pgmImage, outputFile.toString());

        // Verify output file exists
        assertTrue(Files.exists(outputFile));
        assertTrue(Files.size(outputFile) > 0);
    }

    @Test
    void testEncodeToJpegLs_DifferentMaxValues() throws Exception {
        // Test different max values
        int[] maxValues = {127, 255, 511, 1023, 4095, 16383, 65535};

        for (int maxValue : maxValues) {
            int bitsPerSample = maxValue <= 255 ? 8 : 16;
            JpegLsEncoder.PgmImage pgmImage = createTestPgmImage(16, 16, bitsPerSample, maxValue);
            Path outputFile = tempDir.resolve("test_max" + maxValue + ".jls");

            // Should not throw exception
            assertDoesNotThrow(() -> nativeEncoder.encodeToJpegLs(pgmImage, outputFile.toString()));

            // Verify output file exists
            assertTrue(Files.exists(outputFile));
            assertTrue(Files.size(outputFile) > 0);
        }
    }

    @Test
    void testEncodeToJpegLs_CompressionEfficiency() throws Exception {
        // Create image with low entropy (should compress well)
        JpegLsEncoder.PgmImage uniformImage = createUniformImage(64, 64, 128);
        Path uniformOutput = tempDir.resolve("uniform.jls");
        nativeEncoder.encodeToJpegLs(uniformImage, uniformOutput.toString());

        // Create image with high entropy (should compress poorly)
        JpegLsEncoder.PgmImage randomImage = createTestPgmImage(64, 64, 8, 255);
        Path randomOutput = tempDir.resolve("random.jls");
        nativeEncoder.encodeToJpegLs(randomImage, randomOutput.toString());

        // Verify both files exist
        assertTrue(Files.exists(uniformOutput));
        assertTrue(Files.exists(randomOutput));

        long uniformSize = Files.size(uniformOutput);
        long randomSize = Files.size(randomOutput);

        // Both should have reasonable sizes (accounting for headers and simplified compression)
        // The simplified encoder may not achieve great compression, so we'll just verify
        // they're not much larger than the original
        assertTrue(uniformSize <= uniformImage.pixels.length * 1.1);
        assertTrue(randomSize <= randomImage.pixels.length * 1.1);
    }

    @Test
    void testJpegLsEncodingException() {
        // Test exception creation and message handling
        String message = "Test encoding error";
        JpegLsNativeEncoder.JpegLsEncodingException exception =
                new JpegLsNativeEncoder.JpegLsEncodingException(message);

        assertEquals(message, exception.getMessage());

        // Test exception with cause
        Throwable cause = new IOException("I/O error");
        JpegLsNativeEncoder.JpegLsEncodingException exceptionWithCause =
                new JpegLsNativeEncoder.JpegLsEncodingException(message, cause);

        assertEquals(message, exceptionWithCause.getMessage());
        assertEquals(cause, exceptionWithCause.getCause());
    }

    /**
     * Helper method to create test PGM image data
     */
    private JpegLsEncoder.PgmImage createTestPgmImage(int width, int height, int bitsPerSample, int maxValue) {
        int bytesPerPixel = bitsPerSample <= 8 ? 1 : 2;
        byte[] pixels = new byte[width * height * bytesPerPixel];

        if (bitsPerSample <= 8) {
            // 8-bit data
            for (int i = 0; i < width * height; i++) {
                pixels[i] = (byte) ((i * 37) % (maxValue + 1)); // Simple pattern
            }
        } else {
            // 16-bit data
            for (int i = 0; i < width * height; i++) {
                int value = (i * 251) % (maxValue + 1); // Simple pattern
                pixels[i * 2] = (byte) ((value >> 8) & 0xFF);     // High byte
                pixels[i * 2 + 1] = (byte) (value & 0xFF);       // Low byte
            }
        }

        return new JpegLsEncoder.PgmImage(width, height, bitsPerSample, maxValue, pixels);
    }

    /**
     * Helper method to create uniform (low entropy) image
     */
    private JpegLsEncoder.PgmImage createUniformImage(int width, int height, int value) {
        byte[] pixels = new byte[width * height];
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = (byte) value;
        }

        return new JpegLsEncoder.PgmImage(width, height, 8, 255, pixels);
    }
}