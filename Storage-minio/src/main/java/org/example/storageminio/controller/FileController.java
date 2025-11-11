package org.example.storageminio.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.storageminio.DTO.UploadResponse;
import org.example.storageminio.service.FileStorageService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;

    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String bucket) {
        try {
            if (file.isEmpty()) return ResponseEntity.badRequest().body("File is empty");

            String normalized = file.getOriginalFilename().replaceAll("\\s+", "_");
            String objectName = fileStorageService.uploadFile(file, bucket, normalized);
            String actualBucket = fileStorageService.getActualBucket(bucket);

            return ResponseEntity.ok(Map.of(
                    "message", "File uploaded successfully",
                    "fileName", objectName,
                    "minioPath", "/" + actualBucket + "/" + objectName
            ));
        } catch (Exception e) {
            log.error("Upload error: {}", e.getMessage());
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    @GetMapping("/info")
    public ResponseEntity<?> getFileInfo(
            @RequestParam(required = false) String bucket,
            @RequestParam String objectName) {
        if (objectName == null || objectName.isBlank())
            return ResponseEntity.badRequest().body("Object name required");

        String url = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/files/download")
                .queryParam("objectName", objectName)
                .queryParam("bucket", bucket)
                .toUriString();

        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, url).build();
    }

    @GetMapping("/download")
    public ResponseEntity<?> downloadFile(
            @RequestParam(required = false) String bucket,
            @RequestParam String objectName) {
        try {
            if (objectName == null || objectName.isBlank())
                return ResponseEntity.badRequest().body("Object name required");
            return fileStorageService.downloadFile(bucket, objectName);
        } catch (Exception e) {
            log.error("Download error: {}", e.getMessage());
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    @GetMapping("/paths")
    public ResponseEntity<?> listFilePaths(
            @RequestParam(required = false) String bucketName) {
        try {
            List<UploadResponse> files = fileStorageService.listFiles(bucketName);
            String bucket = fileStorageService.getActualBucket(bucketName);

            files.forEach(f -> {
                f.setMinioPath("/" + bucket + "/" + f.getFileName());
                f.setDownloadUrl(buildDownloadUrl(f.getFileName(), bucket));
            });
            return ResponseEntity.ok(files);
        } catch (Exception e) {
            log.error("List error: {}", e.getMessage());
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    private String buildDownloadUrl(String name, String bucket) {
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8);
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/files/download")
                .toUriString() + "?objectName=" + encoded + "&bucket=" + bucket;
    }
}