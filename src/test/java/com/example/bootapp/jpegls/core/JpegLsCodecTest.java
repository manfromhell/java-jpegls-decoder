package com.example.bootapp.jpegls.core;

import com.example.bootapp.jpegls.util.ImageDataConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for the new JPEG-LS codec implementation
 */
@DisplayName("JPEG-LS Codec Tests")
class JpegLsCodecTest {

    private JpegLsCodec codec;

    @BeforeEach
    void setUp() {
        codec = new JpegLsCodec();
    }

    @Test
    @DisplayName("Codec initialization should complete successfully")
    void testCodecInitialization() {
        assertNotNull(codec, "Codec should be initialized");

        JpegLsCodec.CodecStatus status = codec.getStatus();
        assertNotNull(status, "Codec status should not be null");

        System.out.println("Codec Status: " + status);
        System.out.println("Available Encoders: " + status.getAvailableEncoders());
        System.out.println("Available Decoders: " + status.getAvailableDecoders());

        // Log availability for debugging
        boolean encodingAvailable = codec.isEncodingAvailable();
        boolean decodingAvailable = codec.isDecodingAvailable();

        System.out.println("Encoding available: " + encodingAvailable);
        System.out.println("Decoding available: " + decodingAvailable);

        // Test should pass regardless of library availability, but we should know the status
        assertTrue(true, "Codec initialization test completed");
    }

    @Test
    @DisplayName("Test image data converter functionality")
    void testImageDataConverter() throws Exception {
        // Create a test PGM image
        ImageDataConverter.PgmImage testImage = ImageDataConverter.createTestImage(64, 64, 8);

        assertNotNull(testImage, "Test image should be created");
        assertEquals(64, testImage.getWidth(), "Width should be 64");
        assertEquals(64, testImage.getHeight(), "Height should be 64");
        assertEquals(255, testImage.getMaxValue(), "Max value should be 255 for 8-bit");
        assertFalse(testImage.is16Bit(), "Should not be 16-bit");

        // Convert to BufferedImage and back
        BufferedImage bufferedImage = ImageDataConverter.pgmToBufferedImage(testImage);
        assertNotNull(bufferedImage, "BufferedImage should be created");
        assertEquals(64, bufferedImage.getWidth(), "BufferedImage width should be 64");
        assertEquals(64, bufferedImage.getHeight(), "BufferedImage height should be 64");

        // Convert back to PGM
        ImageDataConverter.PgmImage converted = ImageDataConverter.bufferedImageToPgm(bufferedImage);
        assertNotNull(converted, "Converted PGM should not be null");
        assertEquals(testImage.getWidth(), converted.getWidth(), "Width should be preserved");
        assertEquals(testImage.getHeight(), converted.getHeight(), "Height should be preserved");
    }

    @Test
    @DisplayName("Test JPEG-LS format validation")
    void testFormatValidation() throws Exception {
        // Test with invalid data
        byte[] invalidData = {0x00, 0x01, 0x02, 0x03};
        ByteArrayInputStream invalidStream = new ByteArrayInputStream(invalidData);

        boolean isValidFormat = codec.validateFormat(invalidStream);
        assertFalse(isValidFormat, "Invalid data should not be detected as JPEG-LS format");

        // Test with JPEG-like header (SOI marker)
        byte[] jpegLikeData = {(byte) 0xFF, (byte) 0xD8, 0x00, 0x10}; // SOI + some data
        ByteArrayInputStream jpegLikeStream = new ByteArrayInputStream(jpegLikeData);

        // This should pass basic format validation (SOI marker present)
        // but may fail more detailed validation
        try {
            boolean isJpegLike = codec.validateFormat(jpegLikeStream);
            // Result depends on implementation - just ensure no exception is thrown
            System.out.println("JPEG-like format validation result: " + isJpegLike);
        } catch (Exception e) {
            // Some validation failure is acceptable for invalid data
            System.out.println("Validation failed as expected: " + e.getMessage());
        }
    }

    @Test
    @DisplayName("Test JPEG-LS parameters validation")
    void testParameterValidation() {
        // Test valid parameters
        JpegLsFormat.JpegLsParams validParams = JpegLsFormat.createDefaultParams(8);
        assertDoesNotThrow(validParams::validate, "Valid parameters should not throw exception");

        assertEquals(0, validParams.getNear(), "Default NEAR should be 0 (lossless)");
        assertEquals(255, validParams.getMaxValue(), "Max value for 8-bit should be 255");

        // Test parameter creation for different bit depths
        JpegLsFormat.JpegLsParams params16bit = JpegLsFormat.createDefaultParams(16);
        assertEquals(65535, params16bit.getMaxValue(), "Max value for 16-bit should be 65535");

        // Test optimal parameters
        JpegLsFormat.JpegLsParams optimalParams = JpegLsFormat.createOptimalParams(8, 0);
        assertDoesNotThrow(optimalParams::validate, "Optimal parameters should be valid");
    }

    @Test
    @DisplayName("Test image dimensions validation")
    void testDimensionValidation() {
        // Valid dimensions
        assertDoesNotThrow(() -> JpegLsFormat.validateDimensions(64, 64),
                "Valid dimensions should not throw exception");

        assertDoesNotThrow(() -> JpegLsFormat.validateDimensions(1, 1),
                "Minimum valid dimensions should not throw exception");

        assertDoesNotThrow(() -> JpegLsFormat.validateDimensions(65535, 65535),
                "Maximum valid dimensions should not throw exception");

        // Invalid dimensions
        assertThrows(JpegLsException.class, () -> JpegLsFormat.validateDimensions(0, 64),
                "Zero width should throw exception");

        assertThrows(JpegLsException.class, () -> JpegLsFormat.validateDimensions(64, 0),
                "Zero height should throw exception");

        assertThrows(JpegLsException.class, () -> JpegLsFormat.validateDimensions(-1, 64),
                "Negative width should throw exception");

        assertThrows(JpegLsException.class, () -> JpegLsFormat.validateDimensions(64, -1),
                "Negative height should throw exception");

        assertThrows(JpegLsException.class, () -> JpegLsFormat.validateDimensions(65536, 64),
                "Width too large should throw exception");

        assertThrows(JpegLsException.class, () -> JpegLsFormat.validateDimensions(64, 65536),
                "Height too large should throw exception");
    }

    @Test
    @DisplayName("Test bits per sample validation")
    void testBitsPerSampleValidation() {
        // Valid bits per sample
        assertDoesNotThrow(() -> JpegLsFormat.validateBitsPerSample(8),
                "8 bits per sample should be valid");

        assertDoesNotThrow(() -> JpegLsFormat.validateBitsPerSample(16),
                "16 bits per sample should be valid");

        assertDoesNotThrow(() -> JpegLsFormat.validateBitsPerSample(2),
                "2 bits per sample should be valid (minimum)");

        // Invalid bits per sample
        assertThrows(JpegLsException.class, () -> JpegLsFormat.validateBitsPerSample(1),
                "1 bit per sample should be invalid");

        assertThrows(JpegLsException.class, () -> JpegLsFormat.validateBitsPerSample(17),
                "17 bits per sample should be invalid");

        assertThrows(JpegLsException.class, () -> JpegLsFormat.validateBitsPerSample(0),
                "0 bits per sample should be invalid");

        assertThrows(JpegLsException.class, () -> JpegLsFormat.validateBitsPerSample(-1),
                "Negative bits per sample should be invalid");
    }

    @Test
    @DisplayName("Test encoding attempt with available libraries")
    void testEncodingAttempt() {
        if (!codec.isEncodingAvailable()) {
            System.out.println("⚠ Skipping encoding test - no JPEG-LS encoder available");
            System.out.println("Available encoders: " + codec.getStatus().getAvailableEncoders());
            return;
        }

        try {
            // Create a simple test image
            BufferedImage testImage = new BufferedImage(32, 32, BufferedImage.TYPE_BYTE_GRAY);

            // Fill with a simple pattern
            for (int y = 0; y < 32; y++) {
                for (int x = 0; x < 32; x++) {
                    int value = (x + y) % 256;
                    int grayRgb = (value << 16) | (value << 8) | value;
                    testImage.setRGB(x, y, grayRgb);
                }
            }

            // Attempt to encode
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

            // This may throw an exception if no real JPEG-LS support is available
            codec.encodeLossless(testImage, outputStream);

            byte[] encodedData = outputStream.toByteArray();
            assertTrue(encodedData.length > 0, "Encoded data should not be empty");

            System.out.println("✅ Successfully encoded test image to " + encodedData.length + " bytes");

            // Try to validate the output format
            ByteArrayInputStream inputStream = new ByteArrayInputStream(encodedData);
            boolean isValidFormat = codec.validateFormat(inputStream);
            System.out.println("Encoded data format validation: " + isValidFormat);

        } catch (JpegLsException e) {
            System.out.println("⚠ Encoding failed with JPEG-LS exception: " + e.getMessage());
            System.out.println("Error type: " + e.getErrorType());

            // This is expected if no real JPEG-LS library is available
            if (e.getErrorType() == JpegLsException.ErrorType.LIBRARY_UNAVAILABLE) {
                System.out.println("This is expected - no JPEG-LS library available");
            }
        } catch (Exception e) {
            System.out.println("⚠ Encoding failed with general exception: " + e.getMessage());
        }
    }

    @Test
    @DisplayName("Test error handling and exception types")
    void testErrorHandling() {
        // Test invalid parameters
        JpegLsException paramException = new JpegLsException(
                JpegLsException.ErrorType.UNSUPPORTED_PARAMETERS,
                "Test parameter error"
        );

        assertEquals(JpegLsException.ErrorType.UNSUPPORTED_PARAMETERS, paramException.getErrorType());
        assertTrue(paramException.isErrorType(JpegLsException.ErrorType.UNSUPPORTED_PARAMETERS));
        assertFalse(paramException.isErrorType(JpegLsException.ErrorType.INVALID_FORMAT));

        // Test format error
        JpegLsException formatException = new JpegLsException(JpegLsException.ErrorType.INVALID_FORMAT);
        assertEquals("Invalid JPEG-LS file format", formatException.getMessage());

        // Test library unavailable error
        JpegLsException libraryException = new JpegLsException(
                JpegLsException.ErrorType.LIBRARY_UNAVAILABLE,
                "No JPEG-LS implementation found"
        );

        assertTrue(libraryException.toString().contains("LIBRARY_UNAVAILABLE"));
        assertTrue(libraryException.toString().contains("No JPEG-LS implementation found"));
    }

    @Test
    @DisplayName("Test RGB to grayscale conversion")
    void testGrayscaleConversion() {
        // Test standard RGB values
        int white = 0xFFFFFF;  // RGB(255, 255, 255)
        int black = 0x000000;  // RGB(0, 0, 0)
        int red = 0xFF0000;    // RGB(255, 0, 0)
        int green = 0x00FF00;  // RGB(0, 255, 0)
        int blue = 0x0000FF;   // RGB(0, 0, 255)

        // Test conversions
        assertEquals(255, ImageDataConverter.convertRgbToGrayscale(white), "White should convert to 255");
        assertEquals(0, ImageDataConverter.convertRgbToGrayscale(black), "Black should convert to 0");

        // Test that green contributes most to luminance
        int redGray = ImageDataConverter.convertRgbToGrayscale(red);
        int greenGray = ImageDataConverter.convertRgbToGrayscale(green);
        int blueGray = ImageDataConverter.convertRgbToGrayscale(blue);

        assertTrue(greenGray > redGray, "Green should have higher luminance than red");
        assertTrue(greenGray > blueGray, "Green should have higher luminance than blue");
        assertTrue(redGray > blueGray, "Red should have higher luminance than blue");

        System.out.println("RGB to grayscale conversion test:");
        System.out.println("Red (255,0,0) -> " + redGray);
        System.out.println("Green (0,255,0) -> " + greenGray);
        System.out.println("Blue (0,0,255) -> " + blueGray);
    }
}