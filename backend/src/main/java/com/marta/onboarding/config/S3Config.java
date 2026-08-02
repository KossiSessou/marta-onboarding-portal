package com.marta.onboarding.config;

import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class S3Config {

    @Value("${azure.storage.connection-string}")
    private String connectionString;

    @Value("${azure.storage.container-name}")
    private String containerName;

    @Bean
    public BlobContainerClient blobContainerClient() {
        BlobServiceClient serviceClient = new BlobServiceClientBuilder()
            .connectionString(connectionString)
            .buildClient();

        BlobContainerClient container = serviceClient.getBlobContainerClient(containerName);

        // Create the container if it is not there yet.
        //
        // Nothing did this, so an environment whose storage account had no `onboarding-docs`
        // container looked healthy and then failed on the first upload — a 500 landing on the
        // intern, at the point they are most likely to try something. Idempotent, and it surfaces a
        // bad connection string at startup rather than hours later.
        try {
            if (container.createIfNotExists()) {
                log.info("Created blob container '{}'", containerName);
            }
        } catch (Exception e) {
            log.error("Could not reach blob storage container '{}': {}. Document upload and "
                + "download will fail until this is resolved.", containerName, e.getMessage());
        }

        return container;
    }
}
