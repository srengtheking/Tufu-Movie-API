package com.tufu.movie.storage.hls;

/** Where the HLS ladder of an uploaded video stands. */
public enum HlsStatus {
    /** Queued; playback still uses the original MP4. */
    PENDING,
    /** ffmpeg is running. */
    PROCESSING,
    /** {@code master.m3u8} and every rendition are on disk; playback uses HLS. */
    READY,
    /** Transcoding failed (see the error); playback keeps using the original MP4. */
    FAILED
}
