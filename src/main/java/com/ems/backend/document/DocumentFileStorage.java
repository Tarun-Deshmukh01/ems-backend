package com.ems.backend.document;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.UUID;

import com.ems.backend.common.exception.BusinessException;
import com.ems.backend.common.exception.ResourceNotFoundException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class DocumentFileStorage {

    static final long MAX_FILE_SIZE = 10L * 1024 * 1024;

    private final Path storageDirectory;

    public DocumentFileStorage(
            @Value("${app.documents.storage-path:${java.io.tmpdir}/ems-private-documents}") String storagePath) {
        this.storageDirectory = Path.of(storagePath).toAbsolutePath().normalize();
    }

    public StoredFile store(MultipartFile upload) {
        if (upload == null || upload.isEmpty()) {
            throw new BusinessException("A non-empty document file is required.");
        }
        if (upload.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException("Document files must not exceed 10 MB.");
        }

        String originalFileName = sanitizeFileName(upload.getOriginalFilename());
        String extension = extensionOf(originalFileName);
        String contentType = validateContentType(extension, upload.getContentType());
        byte[] content;
        try {
            content = upload.getBytes();
        } catch (IOException exception) {
            throw new DocumentStorageException("Unable to read the uploaded document.", exception);
        }
        if (content.length == 0 || content.length > MAX_FILE_SIZE) {
            throw new BusinessException("Document files must be larger than 0 bytes and no more than 10 MB.");
        }
        validateSignature(content, contentType);

        String storageKey = UUID.randomUUID().toString();
        Path target = resolveStoragePath(storageKey);
        try {
            Files.createDirectories(storageDirectory);
            Files.write(target, content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException exception) {
            throw new DocumentStorageException("Unable to store the uploaded document.", exception);
        }
        return new StoredFile(storageKey, originalFileName, contentType, content.length);
    }

    public byte[] read(String storageKey) {
        Path file = resolveStoragePath(storageKey);
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new ResourceNotFoundException("Document file could not be found.");
        }
        try {
            return Files.readAllBytes(file);
        } catch (IOException exception) {
            throw new DocumentStorageException("Unable to read the stored document.", exception);
        }
    }

    public void delete(String storageKey) {
        Path file = resolveStoragePath(storageKey);
        try {
            Files.deleteIfExists(file);
        } catch (IOException exception) {
            throw new DocumentStorageException("Unable to delete the stored document.", exception);
        }
    }

    private Path resolveStoragePath(String storageKey) {
        try {
            UUID.fromString(storageKey);
        } catch (IllegalArgumentException exception) {
            throw new ResourceNotFoundException("Document file could not be found.");
        }
        Path resolved = storageDirectory.resolve(storageKey).normalize();
        if (!resolved.getParent().equals(storageDirectory)) {
            throw new ResourceNotFoundException("Document file could not be found.");
        }
        return resolved;
    }

    private String sanitizeFileName(String submittedFileName) {
        if (submittedFileName == null || submittedFileName.isBlank()) {
            throw new BusinessException("The document must have a file name.");
        }
        String portableName = submittedFileName.replace('\\', '/');
        String fileName = portableName.substring(portableName.lastIndexOf('/') + 1)
                .replaceAll("[\\p{Cntrl}]", "_")
                .trim();
        if (fileName.isBlank() || fileName.length() > 255) {
            throw new BusinessException("The document file name is invalid.");
        }
        return fileName;
    }

    private String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 1 || dot == fileName.length() - 1) {
            throw new BusinessException("Only PDF, JPEG, and PNG documents are allowed.");
        }
        String extension = fileName.substring(dot).toLowerCase(Locale.ROOT);
        if (!extension.equals(".pdf")
                && !extension.equals(".jpg")
                && !extension.equals(".jpeg")
                && !extension.equals(".png")) {
            throw new BusinessException("Only PDF, JPEG, and PNG documents are allowed.");
        }
        return extension;
    }

    private String validateContentType(String extension, String submittedContentType) {
        String expectedContentType = switch (extension) {
            case ".pdf" -> "application/pdf";
            case ".jpg", ".jpeg" -> "image/jpeg";
            case ".png" -> "image/png";
            default -> throw new BusinessException("The document file type is not supported.");
        };
        if (submittedContentType == null
                || !expectedContentType.equalsIgnoreCase(submittedContentType.trim())) {
            throw new BusinessException("The file extension and MIME type do not match.");
        }
        return expectedContentType;
    }

    private void validateSignature(byte[] content, String contentType) {
        boolean valid = switch (contentType) {
            case "application/pdf" -> beginsWith(content, "%PDF-".getBytes(StandardCharsets.US_ASCII));
            case "image/jpeg" -> content.length >= 3
                    && (content[0] & 0xFF) == 0xFF
                    && (content[1] & 0xFF) == 0xD8
                    && (content[2] & 0xFF) == 0xFF;
            case "image/png" -> beginsWith(content, new byte[] {
                    (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
            });
            default -> false;
        };
        if (!valid) {
            throw new BusinessException("The document content does not match its file type.");
        }
    }

    private boolean beginsWith(byte[] content, byte[] signature) {
        if (content.length < signature.length) {
            return false;
        }
        for (int index = 0; index < signature.length; index++) {
            if (content[index] != signature[index]) {
                return false;
            }
        }
        return true;
    }

    public record StoredFile(String storageKey, String originalFileName, String contentType, long fileSize) {
    }
}
