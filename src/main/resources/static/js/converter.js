// JPEG-LS Converter JavaScript
class JpegLsConverter {
    constructor() {
        this.currentFile = null;
        this.currentFilePath = null;
        this.inputMethod = 'upload'; // 'upload' or 'path'
        this.isConverting = false;
        this.conversionResult = null;

        this.initializeElements();
        this.bindEvents();
    }

    initializeElements() {
        // Method selection elements
        this.uploadTab = document.getElementById('uploadTab');
        this.pathTab = document.getElementById('pathTab');
        this.uploadMethod = document.getElementById('uploadMethod');
        this.pathMethod = document.getElementById('pathMethod');

        // File upload elements
        this.fileInput = document.getElementById('fileInput');
        this.uploadArea = document.getElementById('uploadArea');
        this.fileInfo = document.getElementById('fileInfo');
        this.fileName = document.getElementById('fileName');
        this.fileSize = document.getElementById('fileSize');
        this.removeFileBtn = document.getElementById('removeFile');

        // Local path elements
        this.localFilePath = document.getElementById('localFilePath');
        this.validatePathBtn = document.getElementById('validatePathBtn');
        this.pathFileInfo = document.getElementById('pathFileInfo');
        this.pathFileName = document.getElementById('pathFileName');
        this.pathFilePath = document.getElementById('pathFilePath');
        this.removePathFileBtn = document.getElementById('removePathFile');

        // Control elements
        this.outputFileName = document.getElementById('outputFileName');
        this.convertBtn = document.getElementById('convertBtn');
        this.clearBtn = document.getElementById('clearBtn');

        // Progress elements
        this.progressSection = document.getElementById('progressSection');
        this.progressFill = document.getElementById('progressFill');
        this.progressText = document.getElementById('progressText');

        // Results elements
        this.resultsSection = document.getElementById('resultsSection');
        this.resultInputFile = document.getElementById('resultInputFile');
        this.resultOutputFile = document.getElementById('resultOutputFile');
        this.downloadBtn = document.getElementById('downloadBtn');
        this.newConversionBtn = document.getElementById('newConversionBtn');

        // Error elements
        this.errorSection = document.getElementById('errorSection');
        this.errorMessage = document.getElementById('errorMessage');
        this.retryBtn = document.getElementById('retryBtn');
    }

    bindEvents() {
        // Method selection events
        this.uploadTab.addEventListener('click', () => this.switchToUploadMethod());
        this.pathTab.addEventListener('click', () => this.switchToPathMethod());

        // File upload events
        this.fileInput.addEventListener('change', (e) => this.handleFileSelect(e));
        this.uploadArea.addEventListener('click', () => this.fileInput.click());
        this.uploadArea.addEventListener('dragover', (e) => this.handleDragOver(e));
        this.uploadArea.addEventListener('dragleave', (e) => this.handleDragLeave(e));
        this.uploadArea.addEventListener('drop', (e) => this.handleDrop(e));
        this.removeFileBtn.addEventListener('click', () => this.removeFile());

        // Local path events
        this.validatePathBtn.addEventListener('click', () => this.validateLocalPath());
        this.localFilePath.addEventListener('keypress', (e) => {
            if (e.key === 'Enter') this.validateLocalPath();
        });
        this.removePathFileBtn.addEventListener('click', () => this.removePathFile());

        // Add drag and drop support for local path input (to get file path)
        this.localFilePath.addEventListener('dragover', (e) => this.handlePathDragOver(e));
        this.localFilePath.addEventListener('drop', (e) => this.handlePathDrop(e));

        // Control events
        this.convertBtn.addEventListener('click', () => this.convertFile());
        this.clearBtn.addEventListener('click', () => this.clearAll());

        // Result events
        this.downloadBtn.addEventListener('click', () => this.downloadFile());
        this.newConversionBtn.addEventListener('click', () => this.startNewConversion());
        this.retryBtn.addEventListener('click', () => this.retryConversion());
    }

    // Method switching
    switchToUploadMethod() {
        this.inputMethod = 'upload';
        this.uploadTab.classList.add('active');
        this.pathTab.classList.remove('active');
        this.uploadMethod.style.display = 'block';
        this.pathMethod.style.display = 'none';

        // Clear path method data
        this.currentFilePath = null;
        this.localFilePath.value = '';
        this.pathFileInfo.style.display = 'none';

        this.updateConvertButton();
    }

    switchToPathMethod() {
        this.inputMethod = 'path';
        this.pathTab.classList.add('active');
        this.uploadTab.classList.remove('active');
        this.pathMethod.style.display = 'block';
        this.uploadMethod.style.display = 'none';

        // Clear upload method data
        this.currentFile = null;
        this.fileInput.value = '';
        this.uploadArea.style.display = 'block';
        this.fileInfo.style.display = 'none';

        this.updateConvertButton();
    }

    // Local path handling
    async validateLocalPath() {
        const filePath = this.localFilePath.value.trim();

        if (!filePath) {
            this.showError('Please enter a file path.');
            return;
        }

        if (!filePath.toLowerCase().endsWith('.jls')) {
            this.showError('Please select a JPEG-LS (.jls) file.');
            return;
        }

        try {
            // Validate the path by getting file info
            const response = await fetch(`/api/jpegls/info?filePath=${encodeURIComponent(filePath)}`);
            const result = await response.json();

            if (response.ok && result.success) {
                this.currentFilePath = filePath;
                this.displayPathFileInfo(result.fileInfo);
                this.hideError();
            } else {
                throw new Error(result.error || 'File not found or inaccessible');
            }
        } catch (error) {
            this.showError(`Invalid file path: ${error.message}`);
            this.currentFilePath = null;
            this.pathFileInfo.style.display = 'none';
        }

        this.updateConvertButton();
    }

    displayPathFileInfo(fileInfo) {
        this.pathFileName.textContent = fileInfo.fileName;
        this.pathFilePath.textContent = fileInfo.filePath;
        this.pathFileInfo.style.display = 'block';
    }

    removePathFile() {
        this.currentFilePath = null;
        this.localFilePath.value = '';
        this.pathFileInfo.style.display = 'none';
        this.updateConvertButton();
        this.hideError();
    }

    // Drag and drop for path input
    handlePathDragOver(event) {
        event.preventDefault();
        this.localFilePath.style.borderColor = '#667eea';
    }

    handlePathDrop(event) {
        event.preventDefault();
        this.localFilePath.style.borderColor = '#e2e8f0';

        const files = event.dataTransfer.files;
        if (files.length > 0) {
            // Note: This will show the temporary path, but user needs to provide the actual path
            const file = files[0];
            this.localFilePath.value = file.name; // Browser limitation - can't get full path
            showNotification('Tip: Please enter the full path to this file manually', 'info');
        }
    }

    updateConvertButton() {
        const hasInput = (this.inputMethod === 'upload' && this.currentFile) ||
                         (this.inputMethod === 'path' && this.currentFilePath);
        this.convertBtn.disabled = !hasInput;
    }

    handleFileSelect(event) {
        const file = event.target.files[0];
        if (file) {
            this.selectFile(file);
        }
    }

    handleDragOver(event) {
        event.preventDefault();
        this.uploadArea.classList.add('dragover');
    }

    handleDragLeave(event) {
        event.preventDefault();
        this.uploadArea.classList.remove('dragover');
    }

    handleDrop(event) {
        event.preventDefault();
        this.uploadArea.classList.remove('dragover');

        const files = event.dataTransfer.files;
        if (files.length > 0) {
            this.selectFile(files[0]);
        }
    }

    selectFile(file) {
        // Validate file type
        if (!file.name.toLowerCase().endsWith('.jls')) {
            this.showError('Please select a JPEG-LS (.jls) file.');
            return;
        }

        // Validate file size (100MB limit)
        if (file.size > 100 * 1024 * 1024) {
            this.showError('File size exceeds 100MB limit.');
            return;
        }

        this.currentFile = file;
        this.displayFileInfo(file);
        this.hideError();
        this.hideResults();
    }

    displayFileInfo(file) {
        this.fileName.textContent = file.name;
        this.fileSize.textContent = this.formatFileSize(file.size);

        this.uploadArea.style.display = 'none';
        this.fileInfo.style.display = 'block';
        this.updateConvertButton();
    }

    removeFile() {
        this.currentFile = null;
        this.fileInput.value = '';

        this.uploadArea.style.display = 'block';
        this.fileInfo.style.display = 'none';
        this.updateConvertButton();

        this.hideError();
        this.hideResults();
    }

    formatFileSize(bytes) {
        if (bytes === 0) return '0 Bytes';

        const k = 1024;
        const sizes = ['Bytes', 'KB', 'MB', 'GB'];
        const i = Math.floor(Math.log(bytes) / Math.log(k));

        return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i];
    }

    async convertFile() {
        const hasValidInput = (this.inputMethod === 'upload' && this.currentFile) ||
                             (this.inputMethod === 'path' && this.currentFilePath);

        if (!hasValidInput || this.isConverting) {
            return;
        }

        this.isConverting = true;
        this.showProgress();
        this.hideError();
        this.hideResults();

        try {
            // Update progress
            this.updateProgress(10, 'Preparing file...');

            let response, result;
            const customOutput = this.outputFileName.value.trim();

            if (this.inputMethod === 'upload') {
                // Handle file upload method
                const formData = new FormData();
                formData.append('file', this.currentFile);

                if (customOutput) {
                    formData.append('outputPath', customOutput);
                }

                this.updateProgress(30, 'Uploading file...');

                response = await fetch('/api/jpegls/convert', {
                    method: 'POST',
                    body: formData
                });
            } else {
                // Handle local file path method
                const params = new URLSearchParams({
                    inputPath: this.currentFilePath
                });

                if (customOutput) {
                    params.append('outputPath', customOutput);
                }

                this.updateProgress(30, 'Processing local file...');

                response = await fetch('/api/jpegls/convert-path', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/x-www-form-urlencoded',
                    },
                    body: params
                });
            }

            this.updateProgress(70, 'Converting to PGM...');

            result = await response.json();

            if (response.ok && result.success) {
                this.updateProgress(100, 'Conversion complete!');
                setTimeout(() => {
                    this.showResults(result);
                }, 500);
            } else {
                throw new Error(result.error || 'Conversion failed');
            }

        } catch (error) {
            console.error('Conversion error:', error);
            this.showError(`Conversion failed: ${error.message}`);
        } finally {
            this.isConverting = false;
            setTimeout(() => this.hideProgress(), 1000);
        }
    }

    showProgress() {
        this.progressSection.style.display = 'block';
        this.updateProgress(0, 'Starting conversion...');
    }

    hideProgress() {
        this.progressSection.style.display = 'none';
    }

    updateProgress(percentage, text) {
        this.progressFill.style.width = percentage + '%';
        this.progressText.textContent = text;
    }

    showResults(result) {
        this.conversionResult = result;

        // Display input file name based on method
        let inputFileName = 'N/A';
        if (this.inputMethod === 'upload' && result.inputFileName) {
            inputFileName = result.inputFileName;
        } else if (this.inputMethod === 'path') {
            inputFileName = this.extractFileName(this.currentFilePath || result.inputPath);
        }

        this.resultInputFile.textContent = inputFileName;
        this.resultOutputFile.textContent = this.extractFileName(result.outputPath) || 'N/A';

        this.resultsSection.style.display = 'block';
        this.hideProgress();
    }

    hideResults() {
        this.resultsSection.style.display = 'none';
        this.conversionResult = null;
    }

    extractFileName(filePath) {
        if (!filePath) return '';
        return filePath.split(/[\\/]/).pop();
    }

    async downloadFile() {
        if (!this.conversionResult || !this.conversionResult.outputPath) {
            this.showError('No file available for download.');
            return;
        }

        try {
            // Use the safe download endpoint with just the filename
            const fileName = this.extractFileName(this.conversionResult.outputPath);
            const downloadUrl = `/download-pgm-safe?fileName=${encodeURIComponent(fileName)}`;

            // Create a temporary link and trigger download
            const link = document.createElement('a');
            link.href = downloadUrl;
            link.download = fileName;
            document.body.appendChild(link);
            link.click();
            document.body.removeChild(link);

        } catch (error) {
            console.error('Download error:', error);
            this.showError(`Download failed: ${error.message}`);
        }
    }

    startNewConversion() {
        this.clearAll();
    }

    retryConversion() {
        this.hideError();
        this.convertFile();
    }

    clearAll() {
        // Clear upload method
        this.currentFile = null;
        this.fileInput.value = '';
        this.uploadArea.style.display = 'block';
        this.fileInfo.style.display = 'none';

        // Clear path method
        this.currentFilePath = null;
        this.localFilePath.value = '';
        this.pathFileInfo.style.display = 'none';

        // Clear common elements
        this.outputFileName.value = '';
        this.hideError();
        this.hideResults();
        this.hideProgress();
        this.isConverting = false;
        this.conversionResult = null;

        this.updateConvertButton();
    }

    showError(message) {
        this.errorMessage.textContent = message;
        this.errorSection.style.display = 'block';
        this.hideProgress();
    }

    hideError() {
        this.errorSection.style.display = 'none';
    }
}

// Utility functions
function showNotification(message, type = 'info') {
    // Create notification element
    const notification = document.createElement('div');
    notification.className = `notification notification-${type}`;
    notification.innerHTML = `
        <div class="notification-content">
            <i class="fas fa-${type === 'success' ? 'check-circle' : type === 'error' ? 'exclamation-triangle' : 'info-circle'}"></i>
            <span>${message}</span>
        </div>
    `;

    // Add styles if not already present
    if (!document.querySelector('#notification-styles')) {
        const styles = document.createElement('style');
        styles.id = 'notification-styles';
        styles.textContent = `
            .notification {
                position: fixed;
                top: 20px;
                right: 20px;
                padding: 15px 20px;
                border-radius: 8px;
                color: white;
                z-index: 1000;
                max-width: 400px;
                box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
                transform: translateX(100%);
                transition: transform 0.3s ease;
            }
            .notification-success { background: #48bb78; }
            .notification-error { background: #e53e3e; }
            .notification-info { background: #4299e1; }
            .notification-content {
                display: flex;
                align-items: center;
                gap: 10px;
            }
            .notification.show {
                transform: translateX(0);
            }
        `;
        document.head.appendChild(styles);
    }

    // Add to page
    document.body.appendChild(notification);

    // Animate in
    setTimeout(() => notification.classList.add('show'), 100);

    // Remove after delay
    setTimeout(() => {
        notification.classList.remove('show');
        setTimeout(() => {
            if (notification.parentNode) {
                notification.parentNode.removeChild(notification);
            }
        }, 300);
    }, 4000);
}

// Initialize the converter when the page loads
document.addEventListener('DOMContentLoaded', function() {
    window.jpegLsConverter = new JpegLsConverter();

    console.log('JPEG-LS Converter initialized');
    showNotification('JPEG-LS Converter ready!', 'info');
});

// Global error handler
window.addEventListener('error', function(event) {
    console.error('Global error:', event.error);
    showNotification('An unexpected error occurred. Please try again.', 'error');
});

// Handle unhandled promise rejections
window.addEventListener('unhandledrejection', function(event) {
    console.error('Unhandled promise rejection:', event.reason);
    showNotification('An unexpected error occurred. Please try again.', 'error');
    event.preventDefault();
});