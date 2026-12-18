package com.openpath.service;

import com.openpath.entity.enums.ResourceFormat;
import com.openpath.exception.BusinessRuleException;
import com.openpath.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileStorageService {
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "doc", "docx", "xls", "xlsx", "csv");

    @Value("${app.storage.upload-dir:uploads}")
    private String uploadDirectory;

    @Value("${app.storage.max-bytes:26214400}")
    private long maxBytes;

    private Path root;

    @PostConstruct
    void initialize() {
        try {
            root = Paths.get(uploadDirectory).toAbsolutePath().normalize();
            Files.createDirectories(root);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize the upload directory", ex);
        }
    }

    public StoredFile store(MultipartFile file, ResourceFormat format) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Choose a document to upload");
        }
        if (file.getSize() > maxBytes) {
            throw new BusinessRuleException("Uploaded files must be 25 MB or smaller");
        }

        String suppliedFilename = StringUtils.cleanPath(file.getOriginalFilename() == null ? "resource" : file.getOriginalFilename());
        suppliedFilename = Paths.get(suppliedFilename.replace('\\', '/')).getFileName().toString();
        String originalFilename = suppliedFilename.replaceAll("[^\\p{L}\\p{N}._ ()-]", "_");
        if (originalFilename.isBlank() || originalFilename.length() > 255) {
            throw new BusinessRuleException("Filename must be 1 to 255 characters");
        }
        String extension = extensionOf(originalFilename);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessRuleException("Supported uploads are PDF, DOC, DOCX, XLS, XLSX, and CSV files");
        }
        if (!matchesFormat(extension, format)) {
            throw new BusinessRuleException("The selected format does not match the uploaded file extension");
        }

        String storageKey = UUID.randomUUID() + "." + extension;
        Path destination = root.resolve(storageKey).normalize();
        if (!destination.startsWith(root)) {
            throw new BusinessRuleException("Invalid upload filename");
        }
        try (InputStream input = file.getInputStream()) {
            Files.copy(input, destination, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new BusinessRuleException("The document could not be stored");
        }

        String contentType = Map.of(
                "pdf", "application/pdf",
                "doc", "application/msword",
                "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "xls", "application/vnd.ms-excel",
                "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "csv", "text/csv"
        ).get(extension);
        return new StoredFile(storageKey, originalFilename, contentType, file.getSize());
    }

    public Resource load(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new ResourceNotFoundException("Uploaded file not found");
        }
        Path path = root.resolve(storageKey).normalize();
        if (!path.startsWith(root) || !Files.isRegularFile(path)) {
            throw new ResourceNotFoundException("Uploaded file not found");
        }
        return new FileSystemResource(path);
    }

    public void deleteQuietly(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) return;
        try {
            Path path = root.resolve(storageKey).normalize();
            if (path.startsWith(root)) Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // Cleanup is best effort after a failed transaction.
        }
    }

    private String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 1 || dot == filename.length() - 1) return "";
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private boolean matchesFormat(String extension, ResourceFormat format) {
        return switch (format) {
            case PDF -> extension.equals("pdf");
            case DOC -> extension.equals("doc");
            case DOCX -> extension.equals("docx");
            case XLS -> extension.equals("xls");
            case XLSX -> extension.equals("xlsx");
            case CSV -> extension.equals("csv");
            default -> false;
        };
    }

    public record StoredFile(String storageKey, String originalFilename, String contentType, long sizeBytes) {}
}
