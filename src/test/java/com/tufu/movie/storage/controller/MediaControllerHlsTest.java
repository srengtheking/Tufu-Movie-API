package com.tufu.movie.storage.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.tufu.movie.storage.service.StorageService;

class MediaControllerHlsTest {

    private static final String ID = "0f8b7c1e-2a3d-4e5f-9a8b-7c6d5e4f3a2b";
    private static final String KEY = "videos/" + ID + ".mp4";

    @TempDir
    Path dir;

    private StorageService storage;
    private MockMvc mvc;

    @BeforeEach
    void setUp() throws Exception {
        storage = new StorageService(dir.toString(), Duration.ofHours(4), "test-secret", "");
        mvc = MockMvcBuilders.standaloneSetup(new MediaController(storage)).build();

        Files.write(dir.resolve(KEY), new byte[] { 0, 0, 0, 24 });
        Path hls = storage.hlsDir(KEY);
        Files.createDirectories(hls);
        Files.writeString(hls.resolve("master.m3u8"),
                "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=900000,RESOLUTION=640x360\n360p.m3u8\n");
        Files.writeString(hls.resolve("360p.m3u8"), "#EXTM3U\n#EXTINF:6.0,\n360p_000.ts\n#EXT-X-ENDLIST\n");
        Files.write(hls.resolve("360p_000.ts"), new byte[] { 0x47, 1, 2, 3 });
    }

    /** The signed URL as a path MockMvc can request (drops host and context path). */
    private String signed(String file, Instant expiresAt) {
        String url = storage.signedHlsUrl(KEY, file, expiresAt);
        return url.substring(url.indexOf("/media/"));
    }

    /** Same folder and token as {@code base}, another file: what a player resolves relative URIs to. */
    private static String sibling(String base, String file) {
        return base.substring(0, base.lastIndexOf('/') + 1) + file;
    }

    @Test
    void playlistsAndSegmentsShareOneTokenAndHaveHlsContentTypes() throws Exception {
        String master = signed("master.m3u8", Instant.now().plusSeconds(600));
        assertThat(master).startsWith("/media/videos/hls/" + ID + "/");

        mvc.perform(get(master))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/vnd.apple.mpegurl"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("360p.m3u8")));

        mvc.perform(get(sibling(master, "360p.m3u8")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/vnd.apple.mpegurl"));

        mvc.perform(get(sibling(master, "360p_000.ts")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("video/mp2t"))
                .andExpect(content().bytes(new byte[] { 0x47, 1, 2, 3 }));
    }

    @Test
    void segmentsSupportRangeRequests() throws Exception {
        String segment = signed("360p_000.ts", Instant.now().plusSeconds(600));
        mvc.perform(get(segment).header("Range", "bytes=1-2"))
                .andExpect(status().isPartialContent())
                .andExpect(content().bytes(new byte[] { 1, 2 }));
    }

    @Test
    void rejectsBadExpiredOrForeignTokens() throws Exception {
        String master = signed("master.m3u8", Instant.now().plusSeconds(600));
        String tampered = master.replaceFirst("/[^/]+/master\\.m3u8$", "/AAAA/master.m3u8");
        mvc.perform(get(tampered)).andExpect(status().isForbidden());

        mvc.perform(get(signed("master.m3u8", Instant.now().minusSeconds(5)))).andExpect(status().isForbidden());

        // A token for another video's folder doesn't open this one.
        String otherId = "11111111-2222-3333-4444-555555555555";
        String other = storage.signedHlsUrl("videos/" + otherId + ".mp4", "master.m3u8",
                Instant.now().plusSeconds(600));
        String borrowed = other.substring(other.indexOf("/media/")).replace(otherId, ID);
        mvc.perform(get(borrowed)).andExpect(status().isForbidden());

        // The plain-file token of the original MP4 doesn't open the HLS folder either.
        String mp4 = storage.signedUrl(KEY, Instant.now().plusSeconds(600));
        String query = mp4.substring(mp4.indexOf('?') + 1);
        String exp = query.replaceAll(".*exp=(\\d+).*", "$1");
        String sig = query.replaceAll(".*sig=([^&]+).*", "$1");
        mvc.perform(get("/media/videos/hls/" + ID + "/" + exp + "/" + sig + "/master.m3u8"))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyServesPlaylistAndSegmentNames() throws Exception {
        Files.writeString(storage.hlsDir(KEY).resolve("ffmpeg.log"), "secret");
        mvc.perform(get(sibling(signed("master.m3u8", Instant.now().plusSeconds(600)), "ffmpeg.log")))
                .andExpect(status().isNotFound());
        mvc.perform(get(sibling(signed("master.m3u8", Instant.now().plusSeconds(600)), "480p.m3u8")))
                .andExpect(status().isNotFound());
    }

    @Test
    void originalVideoStillServedWithQueryToken() throws Exception {
        String url = storage.signedUrl(KEY, Instant.now().plusSeconds(600));
        mvc.perform(get(url.substring(url.indexOf("/media/"))))
                .andExpect(status().isOk())
                .andExpect(content().contentType("video/mp4"));
    }
}
