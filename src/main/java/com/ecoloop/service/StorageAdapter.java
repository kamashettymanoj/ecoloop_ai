package com.ecoloop.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Pluggable file storage. Default implementation stores on the local
 * filesystem; a cloud-object-storage adapter (S3/Firebase) can replace it
 * without touching the rest of the application (see docs/DEPLOYMENT.md).
 */
public interface StorageAdapter {

    /** Stores an image and returns its public URL path. */
    String storeImage(MultipartFile file);

    /** Stores multiple images; returns URLs in the same order. */
    List<String> storeImages(List<MultipartFile> files);

    void delete(String urlPath);
}
