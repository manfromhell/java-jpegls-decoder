# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is a Spring Boot application that specializes in JPEG-LS image format conversion. It provides both a web interface and a console application for converting between JPEG-LS (.jls) files and PGM (Portable GrayMap) format using JPEG-LS algorithm.

**Technology Stack:**
- Java 21
- Spring Boot 3.5.6
- Gradle build system
- JAI ImageIO libraries for image processing


## Build and Development Commands

**Build the project:**
```bash
./gradlew build
```

**Compile only:**
```bash
./gradlew compileJava
```

**Run all tests:**
```bash
./gradlew test
```

## Development Notes

**Image Processing:**
- The application specializes in lossless image compression using JPEG-LS standard
- Supports 8-bit grayscale images
- PGM format is used as the primary uncompressed format for testing and validation
- Encoded format is .jls, decoded format is .pgm

**Testing Strategy:**
- Unit tests for individual components
- Roundtrip tests to ensure encoding/decoding fidelity
- Test images are provided in the `test-images/` directory
- Encoded test images are provided in the `encoded-images/` directory

**Console Application:**
- Supports batch operations
- Includes progress indicators and file size reporting
- Can be run independently of the web application