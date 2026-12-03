package com.tufu.movie.playback.dto;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tufu.movie.content.episode.dto.EpisodeResponse;

/**
 * @param url             where to stream from. For an uploaded video whose HLS
 *                        ladder is
 *                        ready this is its {@code master.m3u8} (adaptive
 *                        quality);
 *                        otherwise the original file. Uploaded videos stop
 *                        working at
 *                        {@code expiresAt}
 * @param expiresAt       null for external URLs that don't expire
 * @param qualities       only with an HLS {@code url}: one fixed-quality
 *                        playlist per
 *                        rendition, tallest first, for a manual quality menu
 *                        ("Auto" is
 *                        {@code url} itself)
 * @param positionSeconds where to resume (0 to start from the beginning)
 * @param nextEpisode     the next published episode of the series, if any
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PlaybackResponse(
                String contentType,
                Long contentId,
                String title,
                String subtitle,
                String posterUrl,
                String url,
                Instant expiresAt,
                List<Quality> qualities,
                int positionSeconds,
                Integer durationMinutes,
                Long seriesId,
                EpisodeResponse nextEpisode) {

        /**
         * @param label  e.g. {@code 720p}
         * @param height rendition height in pixels
         * @param url    media playlist of just this rendition (same expiry as
         *               {@code url})
         */
        public record Quality(String label, int height, String url) {
        }
}
