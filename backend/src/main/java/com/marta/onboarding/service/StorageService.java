package com.marta.onboarding.service;

import com.azure.core.util.BinaryData;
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

    /**
     * Opaque storage key. Callers pass an already-sanitized filename (see
     * {@link UploadedFile}); the UUID keeps keys unguessable and collision-free, so a
     * resubmission never overwrites the previous version's blob.
     *
     * The previous implementation spliced the caller's raw extension onto the key and threw NPE
     * when the browser sent no filename.
     */
    public String generateKey(String prefix, String safeFilename) {
        String suffix = safeFilename == null || safeFilename.isBlank() ? "" : "-" + safeFilename;
        return prefix + "/" + UUID.randomUUID() + suffix;
    }

    public void upload(String key, byte[] content, String contentType) {
        BlobClient blobClient = blobContainerClient.getBlobClient(key);
        blobClient.upload(BinaryData.fromBytes(content), true);
        blobClient.setHttpHeaders(new com.azure.storage.blob.models.BlobHttpHeaders()
            .setContentType(contentType));
        log.info("Uploaded {} bytes to azure://{}/{}", content.length,
            blobContainerClient.getBlobContainerName(), key);
    }
}
