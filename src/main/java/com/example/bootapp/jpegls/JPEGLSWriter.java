package com.example.bootapp.jpegls;

import javax.imageio.ImageIO;
import javax.imageio.ImageWriter;
import javax.imageio.ImageWriteParam;
import javax.imageio.IIOImage;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Console application for encoding/decoding between 8-bit grayscale PGM and JPEG-LS (.jls) formats.
 *
 * Encoding Usage:
 *   java JPEGLSWriter <input.pgm> <output.jls>
 *   java JPEGLSWriter <input-directory> <output-directory>
 *   java JPEGLSWriter --batch <input-directory>
 *
 * Decoding Usage:
 *   java JPEGLSWriter --decode <input.jls> <output.pgm>
 *   java JPEGLSWriter --decode <input-directory> <output-directory>
 *   java JPEGLSWriter --decode --batch <input-directory>
 *
 * Features:
 * - Bidirectional conversion (encode/decode)
 * - Single file conversion
 * - Batch directory processing
 * - Progress indicators
 * - File size reporting
 * - Compression ratio calculation
 */
public class JPEGLSWriter {

    private static final String[] ENCODE_EXTENSIONS = {".pgm", ".pnm", ".png", ".jpg", ".jpeg"};
    private static final String[] DECODE_EXTENSIONS = {".jls", ".jpg", ".jpeg"};
    private static boolean verbose = false;
    private static boolean decodeMode = false;

    public static void main(String[] args) {
        if (args.length == 0) {
            printUsage();
            return;
        }

        try {
            if (args.length == 1 && (args[0].equals("--help") || args[0].equals("-h"))) {
                printUsage();
                return;
            }

            // Parse flags
            while (args.length > 0 && args[0].startsWith("--")) {
                if (args[0].equals("--verbose")) {
                    verbose = true;
                    args = Arrays.copyOfRange(args, 1, args.length);
                } else if (args[0].equals("--decode")) {
                    decodeMode = true;
                    args = Arrays.copyOfRange(args, 1, args.length);
                } else if (args[0].equals("--batch")) {
                    // --batch is handled below
                    break;
                } else {
                    System.err.println("Unknown option: " + args[0]);
                    System.exit(1);
                }
            }

            if (args.length == 2 && args[0].equals("--batch")) {
                if (decodeMode) {
                    processBatchDirectoryDecode(args[1]);
                } else {
                    processBatchDirectoryEncode(args[1]);
                }
            } else if (args.length == 2) {
                // Single file or directory processing
                Path inputPath = Paths.get(args[0]);
                Path outputPath = Paths.get(args[1]);

                if (Files.isDirectory(inputPath)) {
                    if (decodeMode) {
                        processDirectoryDecode(inputPath, outputPath);
                    } else {
                        processDirectoryEncode(inputPath, outputPath);
                    }
                } else {
                    if (decodeMode) {
                        decodeSingleFile(inputPath, outputPath);
                    } else {
                        encodeSingleFile(inputPath, outputPath);
                    }
                }
            } else {
                System.err.println("Invalid arguments. Use --help for usage information.");
                System.exit(1);
            }
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            if (verbose) {
                e.printStackTrace();
            }
            System.exit(1);
        }
    }

    private static void printUsage() {
        System.out.println("JPEG-LS Encoder/Decoder Console Application");
        System.out.println("===========================================");
        System.out.println();
        System.out.println("ENCODING Usage:");
        System.out.println("  java JPEGLSWriter [--verbose] <input-file.pgm> <output-file.jls>");
        System.out.println("  java JPEGLSWriter [--verbose] <input-directory> <output-directory>");
        System.out.println("  java JPEGLSWriter [--verbose] --batch <input-directory>");
        System.out.println();
        System.out.println("DECODING Usage:");
        System.out.println("  java JPEGLSWriter [--verbose] --decode <input-file.jls> <output-file.pgm>");
        System.out.println("  java JPEGLSWriter [--verbose] --decode <input-directory> <output-directory>");
        System.out.println("  java JPEGLSWriter [--verbose] --decode --batch <input-directory>");
        System.out.println();
        System.out.println("Options:");
        System.out.println("  --verbose    Enable verbose output");
        System.out.println("  --decode     Switch to decoding mode (JLS → PGM)");
        System.out.println("  --batch      Process directory and save to subdirectory");
        System.out.println("  --help, -h   Show this help message");
        System.out.println();
        System.out.println("Encoding - Supported input formats: " + String.join(", ", ENCODE_EXTENSIONS));
        System.out.println("Decoding - Supported input formats: " + String.join(", ", DECODE_EXTENSIONS));
        System.out.println();
        System.out.println("Examples:");
        System.out.println("  # Encoding");
        System.out.println("  java JPEGLSWriter image.pgm image.jls");
        System.out.println("  java JPEGLSWriter --batch test-images/");
        System.out.println();
        System.out.println("  # Decoding");
        System.out.println("  java JPEGLSWriter --decode image.jls image.pgm");
        System.out.println("  java JPEGLSWriter --decode --batch encoded-images/");
    }

    private static void processBatchDirectoryEncode(String inputDir) throws IOException {
        Path inputPath = Paths.get(inputDir);
        Path outputPath = inputPath.resolve("encoded-images");
        processDirectoryEncode(inputPath, outputPath);
    }

    private static void processBatchDirectoryDecode(String inputDir) throws IOException {
        Path inputPath = Paths.get(inputDir);
        Path outputPath = inputPath.resolve("decoded-images");
        processDirectoryDecode(inputPath, outputPath);
    }

    private static void processDirectoryEncode(Path inputDir, Path outputDir) throws IOException {
        if (!Files.exists(inputDir) || !Files.isDirectory(inputDir)) {
            throw new IOException("Input directory does not exist: " + inputDir);
        }

        // Create output directory if it doesn't exist
        Files.createDirectories(outputDir);

        // Find all supported image files for encoding
        List<Path> imageFiles = Files.walk(inputDir)
                .filter(Files::isRegularFile)
                .filter(path -> {
                    String fileName = path.getFileName().toString().toLowerCase();
                    return Arrays.stream(ENCODE_EXTENSIONS)
                            .anyMatch(fileName::endsWith);
                })
                .collect(Collectors.toList());

        if (imageFiles.isEmpty()) {
            System.out.println("No supported image files found in: " + inputDir);
            return;
        }

        System.out.println("Found " + imageFiles.size() + " image files to process");
        System.out.println("Input directory: " + inputDir);
        System.out.println("Output directory: " + outputDir);
        System.out.println();

        long totalOriginalSize = 0;
        long totalCompressedSize = 0;
        int successCount = 0;
        int errorCount = 0;

        for (int i = 0; i < imageFiles.size(); i++) {
            Path inputFile = imageFiles.get(i);
            String baseName = getBaseName(inputFile.getFileName().toString());
            Path outputFile = outputDir.resolve(baseName + ".jls");

            System.out.printf("[%d/%d] Processing: %s", i + 1, imageFiles.size(), inputFile.getFileName());

            try {
                long originalSize = Files.size(inputFile);
                encodeToJpegLS(inputFile, outputFile);
                long compressedSize = Files.size(outputFile);

                totalOriginalSize += originalSize;
                totalCompressedSize += compressedSize;
                successCount++;

                double compressionRatio = (double) originalSize / compressedSize;
                double spaceSavings = (1.0 - (double) compressedSize / originalSize) * 100;

                System.out.printf(" → %s (%.1fx compression, %.1f%% space saved)%n",
                    outputFile.getFileName(), compressionRatio, spaceSavings);

                if (verbose) {
                    System.out.printf("    Original: %,d bytes, Compressed: %,d bytes%n",
                        originalSize, compressedSize);
                }

            } catch (Exception e) {
                errorCount++;
                System.out.printf(" → ERROR: %s%n", e.getMessage());
                if (verbose) {
                    e.printStackTrace();
                }
            }
        }

        // Print summary
        System.out.println();
        System.out.println("=== Processing Complete ===");
        System.out.printf("Successfully processed: %d files%n", successCount);
        System.out.printf("Errors: %d files%n", errorCount);

        if (totalOriginalSize > 0) {
            double overallRatio = (double) totalOriginalSize / totalCompressedSize;
            double overallSavings = (1.0 - (double) totalCompressedSize / totalOriginalSize) * 100;
            System.out.printf("Total original size: %,d bytes%n", totalOriginalSize);
            System.out.printf("Total compressed size: %,d bytes%n", totalCompressedSize);
            System.out.printf("Overall compression ratio: %.2fx%n", overallRatio);
            System.out.printf("Overall space savings: %.1f%%%n", overallSavings);
        }
    }

    private static void encodeSingleFile(Path inputFile, Path outputFile) throws IOException {
        if (!Files.exists(inputFile)) {
            throw new IOException("Input file does not exist: " + inputFile);
        }

        // Create output directory if needed
        Path outputDir = outputFile.getParent();
        if (outputDir != null) {
            Files.createDirectories(outputDir);
        }

        System.out.println("Encoding: " + inputFile.getFileName() + " → " + outputFile.getFileName());

        long originalSize = Files.size(inputFile);
        encodeToJpegLS(inputFile, outputFile);
        long compressedSize = Files.size(outputFile);

        double compressionRatio = (double) originalSize / compressedSize;
        double spaceSavings = (1.0 - (double) compressedSize / originalSize) * 100;

        System.out.println("Encoding complete!");
        System.out.printf("Original size: %,d bytes%n", originalSize);
        System.out.printf("Compressed size: %,d bytes%n", compressedSize);
        System.out.printf("Compression ratio: %.2fx%n", compressionRatio);
        System.out.printf("Space savings: %.1f%%%n", spaceSavings);
    }

    /**
     * Encode a single image file to JPEG-LS format
     */
    private static void encodeToJpegLS(Path inputFile, Path outputFile) throws IOException {
        // Read the input image
        BufferedImage image = readImage(inputFile);

        if (image == null) {
            throw new IOException("Could not read image file: " + inputFile);
        }

        // Ensure we're working with grayscale images for optimal JPEG-LS compression
        if (image.getType() != BufferedImage.TYPE_BYTE_GRAY) {
            if (verbose) {
                System.out.println("    Converting to grayscale for optimal JPEG-LS compression");
            }
            image = convertToGrayscale(image);
        }

        // Get JPEG-LS writer
        ImageWriter writer = getJpegLSWriter();
        if (writer == null) {
            throw new IOException("JPEG-LS writer not available. Check ImageIO plugins.");
        }

        try (ImageOutputStream output = ImageIO.createImageOutputStream(outputFile.toFile())) {
            // Configure JPEG-LS compression
            ImageWriteParam param = writer.getDefaultWriteParam();

            // Try to set JPEG-LS compression if supported
            try {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                String[] compressionTypes = param.getCompressionTypes();

                if (compressionTypes != null && verbose) {
                    System.out.println("    Available compression types: " + Arrays.toString(compressionTypes));
                }

                // Look for JPEG-LS compression type
                if (compressionTypes != null) {
                    for (String type : compressionTypes) {
                        if (type.toLowerCase().contains("jpeg-ls") || type.toLowerCase().contains("jpegls")) {
                            param.setCompressionType(type);
                            if (verbose) {
                                System.out.println("    Using compression type: " + type);
                            }
                            break;
                        }
                    }
                }
            } catch (UnsupportedOperationException e) {
                if (verbose) {
                    System.out.println("    Compression parameters not supported, using defaults");
                }
            }

            writer.setOutput(output);
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
    }

    /**
     * Read an image file using ImageIO
     */
    private static BufferedImage readImage(Path file) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(file.toFile())) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {
                throw new IOException("No suitable image reader found for: " + file);
            }

            ImageReader reader = readers.next();
            try {
                reader.setInput(input);
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    /**
     * Convert image to grayscale for optimal JPEG-LS compression
     */
    private static BufferedImage convertToGrayscale(BufferedImage original) {
        BufferedImage grayscale = new BufferedImage(
            original.getWidth(),
            original.getHeight(),
            BufferedImage.TYPE_BYTE_GRAY
        );

        grayscale.getGraphics().drawImage(original, 0, 0, null);
        return grayscale;
    }

    /**
     * Get an appropriate ImageWriter for JPEG-LS format
     */
    private static ImageWriter getJpegLSWriter() {
        // Try different format names that might support JPEG-LS
        String[] formatNames = {"JPEG-LS", "jpeg-ls", "jpegls", "JPEG"};

        for (String formatName : formatNames) {
            Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName(formatName);
            if (writers.hasNext()) {
                ImageWriter writer = writers.next();
                if (verbose) {
                    System.out.println("    Using writer: " + writer.getClass().getSimpleName());
                }
                return writer;
            }
        }

        return null;
    }

    // ===== DECODE METHODS =====

    private static void processDirectoryDecode(Path inputDir, Path outputDir) throws IOException {
        if (!Files.exists(inputDir) || !Files.isDirectory(inputDir)) {
            throw new IOException("Input directory does not exist: " + inputDir);
        }

        // Create output directory if it doesn't exist
        Files.createDirectories(outputDir);

        // Find all supported image files for decoding
        List<Path> imageFiles = Files.walk(inputDir)
                .filter(Files::isRegularFile)
                .filter(path -> {
                    String fileName = path.getFileName().toString().toLowerCase();
                    return Arrays.stream(DECODE_EXTENSIONS)
                            .anyMatch(fileName::endsWith);
                })
                .collect(Collectors.toList());

        if (imageFiles.isEmpty()) {
            System.out.println("No supported image files found in: " + inputDir);
            return;
        }

        System.out.println("Found " + imageFiles.size() + " image files to decode");
        System.out.println("Input directory: " + inputDir);
        System.out.println("Output directory: " + outputDir);
        System.out.println();

        long totalOriginalSize = 0;
        long totalDecodedSize = 0;
        int successCount = 0;
        int errorCount = 0;

        for (int i = 0; i < imageFiles.size(); i++) {
            Path inputFile = imageFiles.get(i);
            String baseName = getBaseName(inputFile.getFileName().toString());
            Path outputFile = outputDir.resolve(baseName + ".pgm");

            System.out.printf("[%d/%d] Processing: %s", i + 1, imageFiles.size(), inputFile.getFileName());

            try {
                long originalSize = Files.size(inputFile);
                decodeFromJpegLS(inputFile, outputFile);
                long decodedSize = Files.size(outputFile);

                totalOriginalSize += originalSize;
                totalDecodedSize += decodedSize;
                successCount++;

                double expansionRatio = (double) decodedSize / originalSize;
                double sizeIncrease = ((double) decodedSize / originalSize - 1.0) * 100;

                System.out.printf(" → %s (%.1fx expansion, +%.1f%% size)%n",
                    outputFile.getFileName(), expansionRatio, sizeIncrease);

                if (verbose) {
                    System.out.printf("    Compressed: %,d bytes, Decoded: %,d bytes%n",
                        originalSize, decodedSize);
                }

            } catch (Exception e) {
                errorCount++;
                System.out.printf(" → ERROR: %s%n", e.getMessage());
                if (verbose) {
                    e.printStackTrace();
                }
            }
        }

        // Print summary
        System.out.println();
        System.out.println("=== Decoding Complete ===");
        System.out.printf("Successfully processed: %d files%n", successCount);
        System.out.printf("Errors: %d files%n", errorCount);

        if (totalOriginalSize > 0) {
            double overallRatio = (double) totalDecodedSize / totalOriginalSize;
            double overallIncrease = ((double) totalDecodedSize / totalOriginalSize - 1.0) * 100;
            System.out.printf("Total compressed size: %,d bytes%n", totalOriginalSize);
            System.out.printf("Total decoded size: %,d bytes%n", totalDecodedSize);
            System.out.printf("Overall expansion ratio: %.2fx%n", overallRatio);
            System.out.printf("Overall size increase: %.1f%%%n", overallIncrease);
        }
    }

    private static void decodeSingleFile(Path inputFile, Path outputFile) throws IOException {
        if (!Files.exists(inputFile)) {
            throw new IOException("Input file does not exist: " + inputFile);
        }

        // Create output directory if needed
        Path outputDir = outputFile.getParent();
        if (outputDir != null) {
            Files.createDirectories(outputDir);
        }

        System.out.println("Decoding: " + inputFile.getFileName() + " → " + outputFile.getFileName());

        long originalSize = Files.size(inputFile);
        decodeFromJpegLS(inputFile, outputFile);
        long decodedSize = Files.size(outputFile);

        double expansionRatio = (double) decodedSize / originalSize;
        double sizeIncrease = ((double) decodedSize / originalSize - 1.0) * 100;

        System.out.println("Decoding complete!");
        System.out.printf("Compressed size: %,d bytes%n", originalSize);
        System.out.printf("Decoded size: %,d bytes%n", decodedSize);
        System.out.printf("Expansion ratio: %.2fx%n", expansionRatio);
        System.out.printf("Size increase: %.1f%%%n", sizeIncrease);
    }

    /**
     * Decode a JPEG-LS file to PGM format
     */
    private static void decodeFromJpegLS(Path inputFile, Path outputFile) throws IOException {
        // Read the compressed image
        BufferedImage image = readImage(inputFile);

        if (image == null) {
            throw new IOException("Could not read compressed image file: " + inputFile);
        }

        // Ensure we're working with grayscale images
        if (image.getType() != BufferedImage.TYPE_BYTE_GRAY) {
            if (verbose) {
                System.out.println("    Converting to grayscale");
            }
            image = convertToGrayscale(image);
        }

        // Write as PGM format
        writePgmImage(image, outputFile);
    }

    /**
     * Write a BufferedImage to PGM format
     */
    private static void writePgmImage(BufferedImage image, Path outputFile) throws IOException {
        // Try to use ImageIO first (if PNM writer is available)
        try {
            if (ImageIO.write(image, "PNM", outputFile.toFile())) {
                if (verbose) {
                    System.out.println("    Used ImageIO PNM writer");
                }
                return;
            }
        } catch (Exception e) {
            if (verbose) {
                System.out.println("    ImageIO PNM writer not available, using custom PGM writer");
            }
        }

        // Fallback: write PGM format manually
        writeCustomPgmImage(image, outputFile);
    }

    /**
     * Write a grayscale BufferedImage in custom PGM format
     */
    private static void writeCustomPgmImage(BufferedImage image, Path outputFile) throws IOException {
        int width = image.getWidth();
        int height = image.getHeight();

        try (java.io.FileOutputStream fos = new java.io.FileOutputStream(outputFile.toFile());
             java.io.DataOutputStream dos = new java.io.DataOutputStream(fos)) {

            // Write PGM header
            String header = String.format("P5\n%d %d\n255\n", width, height);
            dos.write(header.getBytes("US-ASCII"));

            // Write pixel data
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int rgb = image.getRGB(x, y);
                    // Extract grayscale value (R, G, B should be equal for grayscale)
                    int gray = (rgb >> 16) & 0xFF;
                    dos.writeByte(gray);
                }
            }

            if (verbose) {
                System.out.println("    Wrote custom PGM format: " + width + "x" + height);
            }
        }
    }

    /**
     * Get the base name of a file (without extension)
     */
    private static String getBaseName(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        return lastDot > 0 ? fileName.substring(0, lastDot) : fileName;
    }
}