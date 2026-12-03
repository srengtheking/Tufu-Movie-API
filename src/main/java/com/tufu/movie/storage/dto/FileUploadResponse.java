package com.tufu.movie.storage.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tufu.movie.storage.hls.HlsStatus;

/**
 * @param key        storage key, e.g. {@code videos/7f3c...mp4}; save it as a movie
 *                   or episode's {@code videoAssetKey}
 * @param path       API-relative path for images, e.g.
 *                   {@code /media/images/7f3c...jpg}; save it as a poster URL
 * @param url        absolute URL to preview the file now (signed and short-lived for
 *                   videos)
 * @param processing videos only: status of the background HLS transcode (PENDING right
 *                   after upload); absent when transcoding is turned off
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FileUploadResponse(String key, String path, String url, String contentType, long size,
        HlsStatus processing) {

    public FileUploadResponse withProcessing(HlsStatus status) {
        return new FileUploadResponse(key, path, url, contentType, size, status);
    }
}
