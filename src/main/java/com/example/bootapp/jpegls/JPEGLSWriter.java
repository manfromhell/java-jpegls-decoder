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
 * Console application for encoding 8-bit grayscale PGM images to JPEG-LS (.jls) format.
 *
 * Usage:
 *   java JPEGLSWriter <input-file> <output-file>
 *   java JPEGLSWriter <input-directory> <output-directory>
 *   java JPEGLSWriter --batch <input-directory>
 *
 * Features:
 * - Single file conversion
 * - Batch directory processing
 * - Progress indicators
 * - File size reporting
 * - Compression ratio calculation
 */
public class JPEGLSWriter {

    private static final String[] SUPPORTED_EXTENSIONS = {".pgm", ".pnm", ".png", ".jpg", ".jpeg"};
    private static boolean verbose = false;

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

            if (args.length >= 1 && args[0].equals("--verbose")) {
                verbose = true;
                args = Arrays.copyOfRange(args, 1, args.length);
            }

            if (args.length == 2 && args[0].equals("--batch")) {
                processBatchDirectory(args[1]);
            } else if (args.length == 2) {
                // Single file or directory processing
                Path inputPath = Paths.get(args[0]);
                Path outputPath = Paths.get(args[1]);

                if (Files.isDirectory(inputPath)) {
                    processDirectory(inputPath, outputPath);
                } else {
                    processSingleFile(inputPath, outputPath);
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
        System.out.println("JPEG-LS Encoder Console Application");
        System.out.println("===================================");
        System.out.println();
        System.out.println("Usage:");
        System.out.println("  java JPEGLSWriter [--verbose] <input-file> <output-file>");
        System.out.println("  java JPEGLSWriter [--verbose] <input-directory> <output-directory>");
        System.out.println("  java JPEGLSWriter [--verbose] --batch <input-directory>");
        System.out.println();
        System.out.println("Options:");
        System.out.println("  --verbose    Enable verbose output");
        System.out.println("  --batch      Process directory and save to 'encoded-images' subdirectory");
        System.out.println("  --help, -h   Show this help message");
        System.out.println();
        System.out.println("Supported input formats: " + String.join(", ", SUPPORTED_EXTENSIONS));
        System.out.println("Output format: .jls (JPEG-LS compressed)");
        System.out.println();
        System.out.println("Examples:");
        System.out.println("  java JPEGLSWriter image.pgm image.jls");
        System.out.println("  java JPEGLSWriter test-images/ encoded-images/");
        System.out.println("  java JPEGLSWriter --batch test-images/");
    }

    private static void processBatchDirectory(String inputDir) throws IOException {
        Path inputPath = Paths.get(inputDir);
        Path outputPath = inputPath.resolve("encoded-images");
        processDirectory(inputPath, outputPath);
    }

    private static void processDirectory(Path inputDir, Path outputDir) throws IOException {
        if (!Files.exists(inputDir) || !Files.isDirectory(inputDir)) {
            throw new IOException("Input directory does not exist: " + inputDir);
        }

        // Create output directory if it doesn't exist
        Files.createDirectories(outputDir);

        // Find all supported image files
        List<Path> imageFiles = Files.walk(inputDir)
                .filter(Files::isRegularFile)
                .filter(path -> {
                    String fileName = path.getFileName().toString().toLowerCase();
                    return Arrays.stream(SUPPORTED_EXTENSIONS)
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

    private static void processSingleFile(Path inputFile, Path outputFile) throws IOException {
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

    /**
     * Get the base name of a file (without extension)
     */
    private static String getBaseName(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        return lastDot > 0 ? fileName.substring(0, lastDot) : fileName;
    }
}