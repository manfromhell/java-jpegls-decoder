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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.awt.Graphics2D;

/**
 * Console application for encoding/decoding between 8-bit grayscale PGM and JPEG-LS (.jls) formats.
 * Supports parallel processing for improved performance on large images and batch operations.
 *
 * Encoding Usage:
 *   java JPEGLSWriter [--parallel] <input.pgm> <output.jls>
 *   java JPEGLSWriter [--parallel] <input-directory> <output-directory>
 *   java JPEGLSWriter [--parallel] --batch <input-directory>
 *
 * Decoding Usage:
 *   java JPEGLSWriter [--parallel] --decode <input.jls> <output.pgm>
 *   java JPEGLSWriter [--parallel] --decode <input-directory> <output-directory>
 *   java JPEGLSWriter [--parallel] --decode --batch <input-directory>
 *
 * Features:
 * - Bidirectional conversion (encode/decode)
 * - Single file conversion with parallel image processing
 * - Batch directory processing with parallel file processing
 * - Progress indicators
 * - File size reporting
 * - Compression ratio calculation
 * - Multi-threaded performance optimization
 */
public class JPEGLSWriter {

    private static final String[] ENCODE_EXTENSIONS = {".pgm", ".pnm", ".png", ".jpg", ".jpeg"};
    private static final String[] DECODE_EXTENSIONS = {".jls", ".jpg", ".jpeg"};
    private static final int PARALLEL_STRIPS = 3; // Number of parallel processing strips
    private static boolean verbose = false;
    private static boolean decodeMode = false;
    private static boolean parallelMode = false;
    private static ExecutorService executorService;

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
                } else if (args[0].equals("--parallel")) {
                    parallelMode = true;
                    args = Arrays.copyOfRange(args, 1, args.length);
                } else if (args[0].equals("--batch")) {
                    // --batch is handled below
                    break;
                } else {
                    System.err.println("Unknown option: " + args[0]);
                    System.exit(1);
                }
            }

            // Initialize executor service if parallel mode is enabled
            if (parallelMode) {
                int threads = Math.max(3, Runtime.getRuntime().availableProcessors());
                executorService = Executors.newFixedThreadPool(threads);
                if (verbose) {
                    System.out.println("Parallel processing enabled with " + threads + " threads");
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
        } finally {
            // Cleanup executor service
            if (executorService != null && !executorService.isShutdown()) {
                executorService.shutdown();
                try {
                    if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                        executorService.shutdownNow();
                    }
                } catch (InterruptedException ie) {
                    executorService.shutdownNow();
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    private static void printUsage() {
        System.out.println("JPEG-LS Encoder/Decoder Console Application");
        System.out.println("===========================================");
        System.out.println();
        System.out.println("ENCODING Usage:");
        System.out.println("  java JPEGLSWriter [--verbose] [--parallel] <input-file.pgm> <output-file.jls>");
        System.out.println("  java JPEGLSWriter [--verbose] [--parallel] <input-directory> <output-directory>");
        System.out.println("  java JPEGLSWriter [--verbose] [--parallel] --batch <input-directory>");
        System.out.println();
        System.out.println("DECODING Usage:");
        System.out.println("  java JPEGLSWriter [--verbose] [--parallel] --decode <input-file.jls> <output-file.pgm>");
        System.out.println("  java JPEGLSWriter [--verbose] [--parallel] --decode <input-directory> <output-directory>");
        System.out.println("  java JPEGLSWriter [--verbose] [--parallel] --decode --batch <input-directory>");
        System.out.println();
        System.out.println("Options:");
        System.out.println("  --verbose    Enable verbose output");
        System.out.println("  --parallel   Enable parallel processing (splits images into 3 parts, processes files in parallel)");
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
        System.out.println("  java JPEGLSWriter --parallel --batch test-images/");
        System.out.println();
        System.out.println("  # Decoding");
        System.out.println("  java JPEGLSWriter --decode image.jls image.pgm");
        System.out.println("  java JPEGLSWriter --parallel --decode --batch encoded-images/");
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

        // Use parallel processing if enabled, otherwise use sequential with detailed stats
        if (parallelMode && executorService != null) {
            processFilesInParallel(imageFiles, outputDir, false);
        } else {
            processFilesWithDetailedStats(imageFiles, outputDir, false);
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
            if (verbose && !parallelMode) {
                System.out.println("    Converting to grayscale for optimal JPEG-LS compression");
            }
            image = parallelMode ? convertToGrayscaleParallel(image) : convertToGrayscale(image);
        } else if (parallelMode && verbose) {
            // For debugging: demonstrate strip processing even on grayscale images
            System.out.println("    Image is already grayscale, demonstrating strip processing...");
            List<BufferedImage> strips = splitImageIntoStrips(image);
            image = combineStripsIntoImage(strips);
            System.out.println("    Strip processing demonstration complete");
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

        // Use parallel processing if enabled, otherwise use sequential with detailed stats
        if (parallelMode && executorService != null) {
            processFilesInParallel(imageFiles, outputDir, true);
        } else {
            processFilesWithDetailedStats(imageFiles, outputDir, true);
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
            if (verbose && !parallelMode) {
                System.out.println("    Converting to grayscale");
            }
            image = parallelMode ? convertToGrayscaleParallel(image) : convertToGrayscale(image);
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

    // ===== PARALLEL PROCESSING METHODS =====

    /**
     * Split a BufferedImage into horizontal strips for parallel processing
     */
    private static List<BufferedImage> splitImageIntoStrips(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int stripHeight = height / PARALLEL_STRIPS;
        List<BufferedImage> strips = new java.util.ArrayList<>();

        for (int i = 0; i < PARALLEL_STRIPS; i++) {
            int startY = i * stripHeight;
            int endY = (i == PARALLEL_STRIPS - 1) ? height : (i + 1) * stripHeight;
            int actualHeight = endY - startY;

            BufferedImage strip = new BufferedImage(width, actualHeight, image.getType());
            Graphics2D g2d = strip.createGraphics();
            g2d.drawImage(image, 0, 0, width, actualHeight, 0, startY, width, endY, null);
            g2d.dispose();

            strips.add(strip);

            if (verbose) {
                System.out.println("    Created strip " + (i + 1) + ": " + width + "x" + actualHeight +
                                 " (rows " + startY + "-" + (endY - 1) + ")");
            }
        }

        return strips;
    }

    /**
     * Combine horizontal strips back into a single image
     */
    private static BufferedImage combineStripsIntoImage(List<BufferedImage> strips) {
        if (strips.isEmpty()) {
            throw new IllegalArgumentException("No strips provided");
        }

        int width = strips.get(0).getWidth();
        int totalHeight = strips.stream().mapToInt(BufferedImage::getHeight).sum();
        int imageType = strips.get(0).getType();

        BufferedImage combinedImage = new BufferedImage(width, totalHeight, imageType);
        Graphics2D g2d = combinedImage.createGraphics();

        int currentY = 0;
        for (int i = 0; i < strips.size(); i++) {
            BufferedImage strip = strips.get(i);
            g2d.drawImage(strip, 0, currentY, null);
            currentY += strip.getHeight();

            if (verbose) {
                System.out.println("    Combined strip " + (i + 1) + " at Y=" + (currentY - strip.getHeight()));
            }
        }

        g2d.dispose();
        return combinedImage;
    }

    /**
     * Convert image to grayscale using parallel processing
     */
    private static BufferedImage convertToGrayscaleParallel(BufferedImage original) {
        if (!parallelMode || executorService == null) {
            return convertToGrayscale(original);
        }

        if (verbose) {
            System.out.println("    Converting to grayscale using parallel processing");
        }

        List<BufferedImage> strips = splitImageIntoStrips(original);
        List<CompletableFuture<BufferedImage>> futures = new java.util.ArrayList<>();

        for (BufferedImage strip : strips) {
            CompletableFuture<BufferedImage> future = CompletableFuture.supplyAsync(() -> {
                BufferedImage grayscaleStrip = new BufferedImage(
                    strip.getWidth(), strip.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
                grayscaleStrip.getGraphics().drawImage(strip, 0, 0, null);
                return grayscaleStrip;
            }, executorService);
            futures.add(future);
        }

        // Wait for all strips to complete and collect results
        List<BufferedImage> processedStrips = futures.stream()
                .map(CompletableFuture::join)
                .collect(Collectors.toList());

        return combineStripsIntoImage(processedStrips);
    }

    /**
     * Process multiple files in parallel for batch operations
     */
    private static void processFilesInParallel(List<Path> files, Path outputDir, boolean isDecoding) {
        if (!parallelMode || executorService == null) {
            // Fall back to sequential processing
            processFilesSequentially(files, outputDir, isDecoding);
            return;
        }

        if (verbose) {
            System.out.println("Processing " + files.size() + " files in parallel");
        }

        List<CompletableFuture<Void>> futures = new java.util.ArrayList<>();
        final Object progressLock = new Object();
        final int[] completedCount = {0};
        final int[] errorCount = {0};

        for (Path inputFile : files) {
            String baseName = getBaseName(inputFile.getFileName().toString());
            String outputExtension = isDecoding ? ".pgm" : ".jls";
            Path outputFile = outputDir.resolve(baseName + outputExtension);

            CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                try {
                    if (isDecoding) {
                        decodeFromJpegLS(inputFile, outputFile);
                    } else {
                        encodeToJpegLS(inputFile, outputFile);
                    }

                    synchronized (progressLock) {
                        completedCount[0]++;
                        System.out.printf("\r[%d/%d] Completed: %s",
                            completedCount[0], files.size(), inputFile.getFileName());
                    }
                } catch (Exception e) {
                    synchronized (progressLock) {
                        errorCount[0]++;
                        System.out.printf("\r[ERROR] Failed: %s - %s%n",
                            inputFile.getFileName(), e.getMessage());
                    }
                }
            }, executorService);

            futures.add(future);
        }

        // Wait for all files to complete
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        System.out.println(); // New line after progress updates
        System.out.printf("Parallel processing complete: %d successful, %d errors%n",
            completedCount[0], errorCount[0]);
    }

    /**
     * Sequential processing with detailed statistics and progress reporting
     */
    private static void processFilesWithDetailedStats(List<Path> files, Path outputDir, boolean isDecoding) {
        long totalOriginalSize = 0;
        long totalProcessedSize = 0;
        int successCount = 0;
        int errorCount = 0;

        for (int i = 0; i < files.size(); i++) {
            Path inputFile = files.get(i);
            String baseName = getBaseName(inputFile.getFileName().toString());
            String outputExtension = isDecoding ? ".pgm" : ".jls";
            Path outputFile = outputDir.resolve(baseName + outputExtension);

            System.out.printf("[%d/%d] Processing: %s", i + 1, files.size(), inputFile.getFileName());

            try {
                long originalSize = Files.size(inputFile);

                if (isDecoding) {
                    decodeFromJpegLS(inputFile, outputFile);
                } else {
                    encodeToJpegLS(inputFile, outputFile);
                }

                long processedSize = Files.size(outputFile);

                totalOriginalSize += originalSize;
                totalProcessedSize += processedSize;
                successCount++;

                double ratio = (double) (isDecoding ? processedSize : originalSize) / (isDecoding ? originalSize : processedSize);
                double savings = isDecoding ?
                    ((double) processedSize / originalSize - 1.0) * 100 :
                    (1.0 - (double) processedSize / originalSize) * 100;

                String operation = isDecoding ? "expansion" : "compression";
                String savingsLabel = isDecoding ? "size increase" : "space saved";

                System.out.printf(" → %s (%.1fx %s, %.1f%% %s)%n",
                    outputFile.getFileName(), ratio, operation, Math.abs(savings), savingsLabel);

                if (verbose) {
                    String inputLabel = isDecoding ? "Compressed" : "Original";
                    String outputLabel = isDecoding ? "Decoded" : "Compressed";
                    System.out.printf("    %s: %,d bytes, %s: %,d bytes%n",
                        inputLabel, originalSize, outputLabel, processedSize);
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
        String operationName = isDecoding ? "Decoding" : "Processing";
        System.out.println("=== " + operationName + " Complete ===");
        System.out.printf("Successfully processed: %d files%n", successCount);
        System.out.printf("Errors: %d files%n", errorCount);

        if (totalOriginalSize > 0) {
            double overallRatio = (double) (isDecoding ? totalProcessedSize : totalOriginalSize) /
                                           (isDecoding ? totalOriginalSize : totalProcessedSize);
            double overallSavings = isDecoding ?
                ((double) totalProcessedSize / totalOriginalSize - 1.0) * 100 :
                (1.0 - (double) totalProcessedSize / totalOriginalSize) * 100;

            String inputLabel = isDecoding ? "compressed" : "original";
            String outputLabel = isDecoding ? "decoded" : "compressed";
            String operation = isDecoding ? "expansion ratio" : "compression ratio";
            String savingsLabel = isDecoding ? "size increase" : "space savings";

            System.out.printf("Total %s size: %,d bytes%n", inputLabel, totalOriginalSize);
            System.out.printf("Total %s size: %,d bytes%n", outputLabel, totalProcessedSize);
            System.out.printf("Overall %s: %.2fx%n", operation, overallRatio);
            System.out.printf("Overall %s: %.1f%%%n", savingsLabel, Math.abs(overallSavings));
        }
    }

    /**
     * Fallback sequential processing for files (simple version)
     */
    private static void processFilesSequentially(List<Path> files, Path outputDir, boolean isDecoding) {
        for (int i = 0; i < files.size(); i++) {
            try {
                Path inputFile = files.get(i);
                String baseName = getBaseName(inputFile.getFileName().toString());
                String outputExtension = isDecoding ? ".pgm" : ".jls";
                Path outputFile = outputDir.resolve(baseName + outputExtension);

                System.out.printf("[%d/%d] Processing: %s", i + 1, files.size(), inputFile.getFileName());

                if (isDecoding) {
                    decodeFromJpegLS(inputFile, outputFile);
                } else {
                    encodeToJpegLS(inputFile, outputFile);
                }

                System.out.printf(" → %s%n", outputFile.getFileName());
            } catch (Exception e) {
                System.out.printf(" → ERROR: %s%n", e.getMessage());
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