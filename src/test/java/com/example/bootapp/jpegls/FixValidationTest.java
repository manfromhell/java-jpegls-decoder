package com.example.bootapp.jpegls;

import com.example.bootapp.jpegls.core.JpegLsCodec;
import com.example.bootapp.jpegls.core.JpegLsException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.context.SpringBootTest;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test that the fixes for error messages and availability detection work correctly
 */
@SpringBootTest
@DisplayName("Fix Validation Tests")
class FixValidationTest {

    @Test
    @DisplayName("Test that error messages show empty lists when no JPEG-LS support is available")
    void testErrorMessagesShowEmptyLists() {
        JpegLsCodec codec = new JpegLsCodec();

        // Verify that encoding is not available
        assertFalse(codec.isEncodingAvailable(), "Encoding should not be available");
        assertFalse(codec.isDecodingAvailable(), "Decoding should not be available");

        // Test encoder error message
        BufferedImage testImage = new BufferedImage(32, 32, BufferedImage.TYPE_BYTE_GRAY);
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        JpegLsException encoderException = assertThrows(JpegLsException.class, () -> {
            codec.encodeLossless(testImage, output);
        });

        String encoderMessage = encoderException.getMessage();
        System.out.println("Encoder error message: " + encoderMessage);

        // Should show empty list of available encoders
        assertTrue(encoderMessage.contains("Available encoders: []"),
            "Error message should show empty list of available encoders");

        // Test decoder error message
        byte[] fakeJlsData = {(byte) 0xFF, (byte) 0xD8, 0x00, 0x10}; // Fake JPEG-LS data
        ByteArrayInputStream input = new ByteArrayInputStream(fakeJlsData);

        JpegLsException decoderException = assertThrows(JpegLsException.class, () -> {
            codec.decode(input);
        });

        String decoderMessage = decoderException.getMessage();
        System.out.println("Decoder error message: " + decoderMessage);

        // Should show empty list of available decoders
        assertTrue(decoderMessage.contains("Available decoders: []"),
            "Error message should show empty list of available decoders");

        System.out.println("✅ Error messages correctly show empty lists");
    }

    @Test
    @DisplayName("Test that codec status correctly reports no available implementations")
    void testCodecStatusCorrectlyReportsUnavailable() {
        JpegLsCodec codec = new JpegLsCodec();
        JpegLsCodec.CodecStatus status = codec.getStatus();

        System.out.println("Codec Status: " + status);

        // Verify status correctly shows no implementations
        assertTrue(status.getAvailableEncoders().isEmpty(),
            "Available encoders list should be empty");
        assertTrue(status.getAvailableDecoders().isEmpty(),
            "Available decoders list should be empty");

        assertFalse(status.hasEncoders(), "Should report no encoders available");
        assertFalse(status.hasDecoders(), "Should report no decoders available");

        // Verify codec methods match status
        assertEquals(status.hasEncoders(), codec.isEncodingAvailable(),
            "Codec encoding availability should match status");
        assertEquals(status.hasDecoders(), codec.isDecodingAvailable(),
            "Codec decoding availability should match status");

        System.out.println("✅ Codec status correctly reports no available implementations");
    }

    @Test
    @DisplayName("Test that service layer properly handles unavailable implementations")
    void testServiceLayerHandlesUnavailableImplementations() {
        JpegLsService service = new JpegLsService(new JpegLsCodec());

        // Verify service correctly reports unavailability
        assertFalse(service.isEncodingAvailable(), "Service should report encoding unavailable");
        assertFalse(service.isDecodingAvailable(), "Service should report decoding unavailable");

        // Test that service operations fail gracefully
        assertThrows(JpegLsService.JlsProcessingException.class, () -> {
            service.convertPgmToJls("nonexistent.pgm", null);
        }, "PGM to JLS conversion should fail gracefully");

        assertThrows(JpegLsService.JlsProcessingException.class, () -> {
            service.convertJlsToPgm("nonexistent.jls", null);
        }, "JLS to PGM conversion should fail gracefully");

        System.out.println("✅ Service layer properly handles unavailable implementations");
    }
}