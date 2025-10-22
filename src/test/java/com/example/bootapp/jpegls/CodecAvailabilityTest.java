package com.example.bootapp.jpegls;

import com.example.bootapp.jpegls.core.JpegLsCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.context.SpringBootTest;

import javax.imageio.ImageIO;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test codec availability and library detection functionality
 */
@SpringBootTest
@DisplayName("Codec Availability Tests")
class CodecAvailabilityTest {

    @Test
    @DisplayName("Test JPEG-LS codec availability detection")
    void testCodecAvailabilityDetection() {
        JpegLsCodec codec = new JpegLsCodec();

        // Test codec status reporting
        JpegLsCodec.CodecStatus status = codec.getStatus();
        assertNotNull(status, "Codec status should not be null");

        // Display current status
        System.out.println("=== JPEG-LS Codec Availability Test ===");
        System.out.println("Codec Status: " + status);
        System.out.println("Available Encoders: " + status.getAvailableEncoders());
        System.out.println("Available Decoders: " + status.getAvailableDecoders());

        // Test boolean flags
        boolean encodingAvailable = codec.isEncodingAvailable();
        boolean decodingAvailable = codec.isDecodingAvailable();

        System.out.println("Encoding Available: " + encodingAvailable);
        System.out.println("Decoding Available: " + decodingAvailable);

        // Verify consistency between status and boolean flags
        assertEquals(status.hasEncoders(), encodingAvailable,
            "Encoder availability should be consistent");
        assertEquals(status.hasDecoders(), decodingAvailable,
            "Decoder availability should be consistent");

        // Log expected behavior
        if (!encodingAvailable) {
            System.out.println("✅ No JPEG-LS encoders available (expected behavior)");
        } else {
            System.out.println("🎉 JPEG-LS encoders are available!");
        }

        if (!decodingAvailable) {
            System.out.println("✅ No JPEG-LS decoders available (expected behavior)");
        } else {
            System.out.println("🎉 JPEG-LS decoders are available!");
        }
    }

    @Test
    @DisplayName("Test ImageIO format detection")
    void testImageIOFormatDetection() {
        System.out.println("\n=== ImageIO Format Detection ===");

        // Get available readers and writers
        String[] readerFormats = ImageIO.getReaderFormatNames();
        String[] writerFormats = ImageIO.getWriterFormatNames();

        System.out.println("Available Reader Formats (" + readerFormats.length + "):");
        Arrays.stream(readerFormats).sorted().forEach(format ->
            System.out.println("  - " + format));

        System.out.println("\nAvailable Writer Formats (" + writerFormats.length + "):");
        Arrays.stream(writerFormats).sorted().forEach(format ->
            System.out.println("  - " + format));

        // Check for JPEG-LS specific formats
        boolean hasJpegLsReader = Arrays.stream(readerFormats)
            .anyMatch(format -> format.toLowerCase().contains("jpeg-ls") ||
                               format.toLowerCase().contains("jpegls"));
        boolean hasJpegLsWriter = Arrays.stream(writerFormats)
            .anyMatch(format -> format.toLowerCase().contains("jpeg-ls") ||
                               format.toLowerCase().contains("jpegls"));

        System.out.println("\nJPEG-LS Format Detection:");
        System.out.println("  JPEG-LS Reader Available: " + hasJpegLsReader);
        System.out.println("  JPEG-LS Writer Available: " + hasJpegLsWriter);

        if (!hasJpegLsReader && !hasJpegLsWriter) {
            System.out.println("✅ No native JPEG-LS support detected (expected)");
            System.out.println("   To enable JPEG-LS support, add specialized libraries like:");
            System.out.println("   - JAI ImageIO with JPEG-LS plugin");
            System.out.println("   - ImageIO-EXT with JPEG-LS support");
            System.out.println("   - CharLS Java bindings");
        } else {
            System.out.println("🎉 JPEG-LS support detected!");
        }

        // Verify that basic formats are available
        assertTrue(Arrays.asList(readerFormats).contains("JPEG"), "JPEG reader should be available");
        assertTrue(Arrays.asList(writerFormats).contains("JPEG"), "JPEG writer should be available");
        assertTrue(Arrays.asList(readerFormats).contains("PNG"), "PNG reader should be available");
        assertTrue(Arrays.asList(writerFormats).contains("PNG"), "PNG writer should be available");
    }

    @Test
    @DisplayName("Test service integration with codec availability")
    void testServiceIntegrationWithCodecAvailability() {
        System.out.println("\n=== Service Integration Test ===");

        JpegLsService service = new JpegLsService(new JpegLsCodec());

        // Test service status methods
        boolean serviceEncodingAvailable = service.isEncodingAvailable();
        boolean serviceDecodingAvailable = service.isDecodingAvailable();

        System.out.println("Service Encoding Available: " + serviceEncodingAvailable);
        System.out.println("Service Decoding Available: " + serviceDecodingAvailable);

        // Get codec status through service
        JpegLsCodec.CodecStatus status = service.getCodecStatus();
        assertNotNull(status, "Service should provide codec status");

        // Verify service methods reflect codec availability
        assertEquals(status.hasEncoders(), serviceEncodingAvailable,
            "Service encoding availability should match codec status");
        assertEquals(status.hasDecoders(), serviceDecodingAvailable,
            "Service decoding availability should match codec status");

        System.out.println("✅ Service integration with codec availability working correctly");
    }
}