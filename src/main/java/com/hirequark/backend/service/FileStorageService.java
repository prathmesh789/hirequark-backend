package com.hirequark.backend.service;

import com.hirequark.backend.entity.StoredFile;
import com.hirequark.backend.exception.InvalidOperationException;
import com.hirequark.backend.exception.ResourceNotFoundException;
import com.hirequark.backend.repository.StoredFileRepository;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = Set.of(".png", ".jpg", ".jpeg", ".webp");
    private static final long MAX_PHOTO_BYTES = 2L * 1024 * 1024; // 2MB
    private static final long MAX_RESUME_BYTES = 5L * 1024 * 1024; // 5MB

    private final StoredFileRepository storedFileRepository;
    private final Path rootUploadDir;

    public FileStorageService(
            StoredFileRepository storedFileRepository,
            @Value("${hirequark.upload.dir:uploads}") String uploadDir) {
        this.storedFileRepository = storedFileRepository;
        this.rootUploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String storeResume(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_RESUME_BYTES) {
            throw new InvalidOperationException("Resume PDF must be 5MB or smaller.");
        }

        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        if (!originalName.endsWith(".pdf") || (!contentType.contains("pdf") && !contentType.isEmpty())) {
            throw new InvalidOperationException("Resume must be a valid PDF (.pdf) file.");
        }

        String storedFilename = UUID.randomUUID() + ".pdf";
        saveToDatabase("resumes", storedFilename, MediaType.APPLICATION_PDF_VALUE, file);
        return "/api/files/resumes/" + storedFilename;
    }

    public String storePhoto(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_PHOTO_BYTES) {
            throw new InvalidOperationException("Profile photo / logo must be 2MB or smaller.");
        }

        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        String ext = extractExtension(originalName);
        if (!ALLOWED_IMAGE_EXTENSIONS.contains(ext) || (!contentType.startsWith("image/") && !contentType.isEmpty())) {
            throw new InvalidOperationException("Photo/logo must be a PNG, JPG, JPEG, or WEBP image.");
        }

        String storedFilename = UUID.randomUUID() + ext;
        String resolvedContentType = resolveImageContentType(ext);
        saveToDatabase("photos", storedFilename, resolvedContentType, file);
        return "/api/files/photos/" + storedFilename;
    }

    public Resource loadFile(String category, String filename) {
        if (!"resumes".equals(category) && !"photos".equals(category)) {
            throw new InvalidOperationException("Invalid file category.");
        }
        if (filename == null || filename.isBlank() || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new InvalidOperationException("Invalid filename.");
        }

        Optional<StoredFile> dbFile = storedFileRepository.findByCategoryAndFilename(category, filename);
        if (dbFile.isPresent()) {
            return new ByteArrayResource(dbFile.get().getData()) {
                @Override
                public String getFilename() {
                    return filename;
                }
            };
        }

        // Fallback to local filesystem for any legacy dev files uploaded before DB persistence
        Path categoryDir = rootUploadDir.resolve(category).normalize();
        Path targetFile = categoryDir.resolve(filename).normalize();
        if (!targetFile.startsWith(categoryDir) || !Files.exists(targetFile)) {
            throw new ResourceNotFoundException("File not found: " + filename);
        }

        try {
            Resource resource = new UrlResource(targetFile.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("File not readable: " + filename);
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Invalid file path: " + filename);
        }
    }

    private void saveToDatabase(String category, String storedFilename, String contentType, MultipartFile file) {
        try {
            StoredFile entity = new StoredFile(category, storedFilename, contentType, file.getBytes());
            storedFileRepository.save(entity);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read uploaded file.", ex);
        }
    }

    private String resolveImageContentType(String ext) {
        if (".png".equals(ext)) {
            return MediaType.IMAGE_PNG_VALUE;
        }
        if (".webp".equals(ext)) {
            return "image/webp";
        }
        return MediaType.IMAGE_JPEG_VALUE;
    }

    private String extractExtension(String filename) {
        int dotIdx = filename.lastIndexOf('.');
        return dotIdx >= 0 ? filename.substring(dotIdx) : "";
    }
}
