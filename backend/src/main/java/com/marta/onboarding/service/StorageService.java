package com.marta.onboarding.service;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageService {

    private final BlobContainerClient blobContainerClient;

    public String upload(String key, InputStream inputStream, String contentType) throws IOException {
        BlobClient blobClient = blobContainerClient.getBlobClient(key);
        blobClient.upload(inputStream, -1, true);
        blobClient.setHttpHeaders(new com.azure.storage.blob.models.BlobHttpHeaders().setContentType(contentType));
        log.info("Uploaded file to azure://{}/{}", blobContainerClient.getBlobContainerName(), key);
        return key;
    }

    public InputStream download(String key) {
        BlobClient blobClient = blobContainerClient.getBlobClient(key);
        return blobClient.openInputStream();
    }

    public void delete(String key) {
        BlobClient blobClient = blobContainerClient.getBlobClient(key);
        blobClient.delete();
        log.info("Deleted file from azure://{}/{}", blobContainerClient.getBlobContainerName(), key);
    }

    public String generateKey(String prefix, String originalFilename) {
        String ext = "";
        int dotIndex = originalFilename.lastIndexOf('.');
        if (dotIndex > 0) {
            ext = originalFilename.substring(dotIndex);
        }
        return prefix + "/" + UUID.randomUUID() + ext;
    }
}
