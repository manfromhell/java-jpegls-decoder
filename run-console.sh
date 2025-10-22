#!/bin/bash

# JPEG-LS Console Application Runner
# Usage: ./run-console.sh [options] [args...]

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Check if Gradle is available
if ! command -v ./gradlew &> /dev/null; then
    echo -e "${RED}Error: Gradle wrapper not found${NC}"
    exit 1
fi

# Function to print usage
print_usage() {
    echo -e "${BLUE}JPEG-LS Console Application Runner${NC}"
    echo "======================================"
    echo
    echo "Usage:"
    echo "  ./run-console.sh help                           - Show JPEG-LS app help"
    echo "  ./run-console.sh [file.pgm] [output.jls]        - Encode single file"
    echo "  ./run-console.sh [input-dir] [output-dir]       - Process directory"
    echo "  ./run-console.sh --batch [input-dir]            - Batch process to 'encoded-images'"
    echo "  ./run-console.sh --verbose [args...]            - Enable verbose output"
    echo
    echo "Examples:"
    echo "  ./run-console.sh test-images/test001.pgm test001.jls"
    echo "  ./run-console.sh test-images/ encoded-images/"
    echo "  ./run-console.sh --batch test-images/"
    echo "  ./run-console.sh --verbose --batch test-images/"
    echo
}

# Check arguments
if [ $# -eq 0 ] || [ "$1" = "--help" ] || [ "$1" = "-h" ]; then
    print_usage
    exit 0
fi

# Build the project first
echo -e "${YELLOW}Building project...${NC}"
if ! ./gradlew compileJava --quiet; then
    echo -e "${RED}Build failed${NC}"
    exit 1
fi
echo -e "${GREEN}Build successful${NC}"
echo

# Add current directory to classpath for finding test images
CLASSPATH="build/classes/java/main:build/libs/*:."

# Run the application
echo -e "${BLUE}Running JPEG-LS Console Application...${NC}"
echo

if ! java -cp "$CLASSPATH" com.example.bootapp.jpegls.JPEGLSWriter "$@"; then
    echo -e "${RED}Application execution failed${NC}"
    exit 1
fi

echo
echo -e "${GREEN}Application completed successfully${NC}"