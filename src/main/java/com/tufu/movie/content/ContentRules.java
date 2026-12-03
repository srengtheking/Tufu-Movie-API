package com.tufu.movie.content;

import java.time.Instant;

import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.exception.BadRequestException;
import com.tufu.movie.storage.service.StorageService;

/** Validation shared by movies and episodes. */
public final class ContentRules {

    private ContentRules() {
    }

    /** Null for blank; otherwise must be an existing uploaded video. */
    public static String videoAssetKey(String key, StorageService storage) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String trimmed = key.trim();
        if (!trimmed.startsWith("videos/") || !StorageService.isValidKey(trimmed) || !storage.exists(trimmed)) {
            throw new BadRequestException("The uploaded video was not found. Upload it again.");
        }
        return trimmed;
    }

    /** Null for blank; otherwise must be an http(s) URL. */
    public static String externalUrl(String url, String field) {
        if (url == null || url.isBlank()) {
            return null;
        }
        String trimmed = url.trim();
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            throw new BadRequestException(field + " must start with http:// or https://");
        }
        return trimmed;
    }

    /** Publishing needs a video; first publish stamps publishedAt. */
    public static Instant applyStatus(ContentStatus newStatus, boolean hasVideo, Instant publishedAt, String what) {
        if (newStatus == ContentStatus.PUBLISHED && !hasVideo) {
            throw new BadRequestException("Add a video before publishing this " + what);
        }
        if (newStatus == ContentStatus.PUBLISHED && publishedAt == null) {
            return Instant.now();
        }
        return publishedAt;
    }
}
