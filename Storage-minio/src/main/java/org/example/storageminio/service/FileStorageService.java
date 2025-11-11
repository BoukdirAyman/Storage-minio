package org.example.storageminio.service;


import io.minio.*;
import io.minio.messages.Item;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.storageminio.DTO.UploadResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileStorageService {

    private final MinioClient minioClient;

    @Value("${minio.bucket.content}")
    private String defaultBucket;

    public String uploadFile(MultipartFile file, String bucket, String filename) {
        try (InputStream in = file.getInputStream()) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(getActualBucket(bucket))
                    .object(filename)
                    .stream(in, file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());
            log.info("File uploaded: {}", filename);
            return filename;
        } catch (Exception e) {
            throw new RuntimeException("Upload failed: " + e.getMessage(), e);
        }
    }

    public ResponseEntity<InputStreamResource> downloadFile(String bucket, String objectName) {
        try {
            InputStream stream = minioClient.getObject(GetObjectArgs.builder()
                    .bucket(getActualBucket(bucket))
                    .object(objectName)
                    .build());

            String encoded = URLEncoder.encode(objectName, StandardCharsets.UTF_8)
                    .replace("+", "%20");

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(new InputStreamResource(stream));
        } catch (Exception e) {
            throw new RuntimeException("Download failed: " + e.getMessage(), e);
        }
    }

    public List<UploadResponse> listFiles(String bucket) {
        List<UploadResponse> files = new ArrayList<>();
        String actualBucket = getActualBucket(bucket);

        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(actualBucket)
                            .recursive(true)
                            .build());

            for (Result<Item> r : results) {
                Item item = r.get();
                if (!item.isDir()) {
                    files.add(new UploadResponse(
                            item.objectName(),
                            "/" + actualBucket + "/" + item.objectName()
                    ));
                }
            }
            return files;
        } catch (Exception e) {
            throw new RuntimeException("List failed: " + e.getMessage(), e);
        }
    }

    public String getActualBucket(String bucket) {
        return (bucket != null && !bucket.isEmpty()) ? bucket : defaultBucket;
    }
}