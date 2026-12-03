package com.tufu.movie.storage.dto;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tufu.movie.storage.hls.HlsStatus;
import com.tufu.movie.storage.hls.VideoRendition;

/** Admin view of a video's HLS transcode. {@code status} is null when it was never queued. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record HlsStatusResponse(String key, HlsStatus status, List<Integer> heights, String error,
        Instant updatedAt) {

    public static HlsStatusResponse of(String key, VideoRendition rendition) {
        if (rendition == null) {
            return new HlsStatusResponse(key, null, null, null, null);
        }
        return new HlsStatusResponse(key, rendition.getStatus(),
                rendition.heightList().isEmpty() ? null : rendition.heightList(),
                rendition.getError(), rendition.getUpdatedAt());
    }
}
