package com.tufu.movie.storage;

import java.net.URI;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Uploaded media is stored as a path relative to the API
 * ({@code /media/images/abc.jpg})
 * and turned into an absolute URL per request. That way the URL uses whatever
 * host the
 * caller reached the API on: {@code localhost} from a browser, {@code 10.0.2.2}
 * from the
 * Android emulator, or the public host behind a proxy.
 */
@Component
public class MediaUrls {

    private static volatile String contextPath = "";

    public MediaUrls(@Value("${server.servlet.context-path:}") String configuredContextPath) {
        setContextPath(configuredContextPath);
    }

    static void setContextPath(String value) {
        contextPath = value == null ? "" : value.replaceAll("/+$", "");
    }

    /**
     * Absolute URL for a stored value. External URLs pass through; blank becomes
     * null.
     */
    public static String toAbsolute(String stored) {
        if (stored == null || stored.isBlank()) {
            return null;
        }
        if (!stored.startsWith("/")) {
            return stored;
        }
        try {
            return ServletUriComponentsBuilder.fromCurrentContextPath().path(stored).toUriString();
        } catch (IllegalStateException noCurrentRequest) {
            return contextPath + stored;
        }
    }

    /**
     * Normalizes a URL submitted by the admin before saving. A URL that points at
     * this API's
     * own {@code /media/} endpoint (as returned by {@link #toAbsolute}) is stored
     * as the
     * relative path, so it keeps working from other hosts.
     */
    public static String toStored(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        String value = input.trim();
        if (value.startsWith("/media/")) {
            return value;
        }
        try {
            URI uri = URI.create(value);
            String path = uri.getPath();
            String marker = contextPath + "/media/";
            if (uri.getScheme() != null && path != null && path.startsWith(marker) && uri.getQuery() == null) {
                return path.substring(contextPath.length());
            }
        } catch (IllegalArgumentException notAUri) {
            // Saved as typed; the admin sees it as-is.
        }
        return value;
    }
}
