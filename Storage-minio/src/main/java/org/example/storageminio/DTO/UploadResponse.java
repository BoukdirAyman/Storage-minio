package org.example.storageminio.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UploadResponse {
    private String fileName;
    private String minioPath;
    private String downloadUrl;

    public UploadResponse(String fileName, String minioPath) {
        this.fileName = fileName;
        this.minioPath = minioPath;
    }
}