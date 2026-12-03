package com.tufu.movie.storage;

import java.util.Map;

/**
 * What an upload is for. Each kind has its own folder, accepted types and size
 * limit.
 */
public enum MediaKind {

    IMAGE("images", 10L * 1024 * 1024, Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif")),

    VIDEO("videos", Long.MAX_VALUE, Map.of(
            "video/mp4", "mp4",
            "video/webm", "webm",
            "video/quicktime", "mov"));

    private final String folder;
    private final long maxBytes;
    private final Map<String, String> extensions;

    MediaKind(String folder, long maxBytes, Map<String, String> extensions) {
        this.folder = folder;
        this.maxBytes = maxBytes;
        this.extensions = extensions;
    }

    public String folder() {
        return folder;
    }

    public long maxBytes() {
        return maxBytes;
    }

    /** File extension for an accepted content type, or null. */
    public String extensionFor(String contentType) {
        return contentType == null ? null : extensions.get(contentType.toLowerCase());
    }

    public String contentTypeFor(String extension) {
        return extensions.entrySet().stream()
                .filter(e -> e.getValue().equalsIgnoreCase(extension))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse("application/octet-stream");
    }

    public static MediaKind fromFolder(String folder) {
        for (MediaKind kind : values()) {
            if (kind.folder.equals(folder)) {
                return kind;
            }
        }
        return null;
    }
}
