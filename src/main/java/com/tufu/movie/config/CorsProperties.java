package com.tufu.movie.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Browser origins allowed to call the API, one list per client app.
 * Bound from {@code app.cors.*} in application.yaml. Each list accepts exact
 * origins ({@code https://admin.tufu.com}) or patterns ({@code https://*.tufu.com}).
 *
 * @param webClientOrigins the public website for viewers
 * @param webAdminOrigins  the admin dashboard
 * @param mobileOrigins    the mobile app's WebView origins (Capacitor/Ionic/Expo web);
 *                         fully native apps don't use CORS and don't need an entry
 */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(
        List<String> webClientOrigins,
        List<String> webAdminOrigins,
        List<String> mobileOrigins) {

    public CorsProperties {
        webClientOrigins = webClientOrigins == null ? List.of() : List.copyOf(webClientOrigins);
        webAdminOrigins = webAdminOrigins == null ? List.of() : List.copyOf(webAdminOrigins);
        mobileOrigins = mobileOrigins == null ? List.of() : List.copyOf(mobileOrigins);
    }
}
