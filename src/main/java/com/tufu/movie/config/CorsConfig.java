package com.tufu.movie.config;

import java.util.List;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * CORS for the three clients: web client, web admin and mobile app.
 * Origins come from {@link CorsProperties} so each environment sets its own
 * through environment variables, without code changes.
 */
@Configuration
@EnableConfigurationProperties(CorsProperties.class)
public class CorsConfig {

	private static final Logger log = LoggerFactory.getLogger(CorsConfig.class);

	@Bean
	public CorsConfigurationSource corsConfigurationSource(CorsProperties properties) {

		List<String> origins = Stream.of(
						properties.webClientOrigins(),
						properties.webAdminOrigins(),
						properties.mobileOrigins())
				.flatMap(List::stream)
				.map(String::trim)
				.filter(origin -> !origin.isEmpty())
				.distinct()
				.toList();

		if (origins.contains("*")) {
			throw new IllegalStateException(
					"app.cors origins must not contain \"*\" because credentials are allowed; "
							+ "list each origin or use a pattern like https://*.example.com");
		}

		log.info("CORS allowed origins: {}", origins);

		CorsConfiguration configuration = new CorsConfiguration();

		// Patterns allow entries like https://*.tufu.com as well as exact origins.
		configuration.setAllowedOriginPatterns(origins);

		configuration.setAllowedMethods(List.of(
				"GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));

		configuration.setAllowedHeaders(List.of(
				"Authorization", "Content-Type", "Accept", "X-Requested-With", "Range"));

		configuration.setExposedHeaders(List.of("Authorization"));

		configuration.setAllowCredentials(true);

		// Browsers may cache the preflight response for an hour.
		configuration.setMaxAge(3600L);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();

		source.registerCorsConfiguration("/**", configuration);

		return source;
	}
}
