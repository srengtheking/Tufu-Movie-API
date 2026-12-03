package com.tufu.movie.storage.hls;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.tufu.movie.playback.dto.PlaybackResponse;
import com.tufu.movie.playback.service.PlaybackServiceAccess;
import com.tufu.movie.storage.controller.MediaController;
import com.tufu.movie.storage.service.StorageService;

/**
 * Runs the real ffmpeg on a generated clip: upload → HLS ladder + fast start → playback
 * URL → playlists and segments served with one token. Skipped when ffmpeg isn't installed.
 */
class HlsTranscoderFfmpegTest {

    private static final String ID = "0f8b7c1e-2a3d-4e5f-9a8b-7c6d5e4f3a2b";
    private static final String KEY = "videos/" + ID + ".mp4";

    @TempDir
    Path dir;

    @Test
    void transcodesUploadIntoPlayableLadder() throws Exception {
        assumeTrue(runs("ffmpeg", "-version"), "ffmpeg not installed");

        StorageService storage = new StorageService(dir.toString(), Duration.ofHours(4), "test-secret", "");
        Path original = dir.resolve(KEY);
        // 720p clip with audio, written WITHOUT fast start (moov at the end).
        assertThat(runs("ffmpeg", "-hide_banner", "-loglevel", "error", "-y",
                "-f", "lavfi", "-i", "testsrc2=size=1280x720:rate=30:duration=14",
                "-f", "lavfi", "-i", "sine=frequency=440:duration=14",
                "-c:v", "libx264", "-preset", "ultrafast", "-c:a", "aac", "-shortest",
                original.toString())).isTrue();
        assertThat(moovBeforeMdat(original)).isFalse();

        Map<String, VideoRendition> rows = new ConcurrentHashMap<>();
        VideoRenditionRepository repo = mock(VideoRenditionRepository.class);
        when(repo.findById(anyString())).thenAnswer(i -> Optional.ofNullable(rows.get(i.<String>getArgument(0))));
        when(repo.save(any())).thenAnswer(i -> {
            VideoRendition r = i.getArgument(0);
            rows.put(r.getAssetKey(), r);
            return r;
        });

        HlsTranscoder transcoder = new HlsTranscoder(repo, storage, true, "ffmpeg", "ffprobe", 1, Duration.ofMinutes(5));
        transcoder.run(KEY);

        VideoRendition row = rows.get(KEY);
        assertThat(row.getError()).isNull();
        assertThat(row.getStatus()).isEqualTo(HlsStatus.READY);
        assertThat(row.heightList()).containsExactly(360, 480, 720);

        Path hls = storage.hlsDir(KEY);
        String master = Files.readString(hls.resolve("master.m3u8"));
        assertThat(master).contains("360p.m3u8", "480p.m3u8", "720p.m3u8", "RESOLUTION=1280x720", "BANDWIDTH=");
        assertThat(Files.readString(hls.resolve("720p.m3u8"))).contains("720p_000.ts", "#EXT-X-ENDLIST");
        assertThat(hls.resolve("720p_001.ts")).exists();
        assertThat(hls.resolve("ffmpeg.log")).doesNotExist();
        assertThat(hls.resolveSibling(ID + ".tmp")).doesNotExist();
        // Original was rewritten in place with the moov atom first.
        assertThat(moovBeforeMdat(original)).isTrue();

        // Playback picks the master playlist; every file opens with its token.
        PlaybackResponse.Quality top = PlaybackServiceAccess.qualities(storage, repo, KEY).get(0);
        String masterUrl = PlaybackServiceAccess.url(storage, repo, KEY);
        assertThat(masterUrl).endsWith("/master.m3u8");
        assertThat(top.label()).isEqualTo("720p");

        MockMvc mvc = MockMvcBuilders.standaloneSetup(new MediaController(storage)).build();
        String base = masterUrl.substring(masterUrl.indexOf("/media/"), masterUrl.lastIndexOf('/') + 1);
        mvc.perform(get(base + "master.m3u8")).andExpect(status().isOk())
                .andExpect(content().contentType("application/vnd.apple.mpegurl"));
        mvc.perform(get(base + "480p.m3u8")).andExpect(status().isOk())
                .andExpect(content().contentType("application/vnd.apple.mpegurl"));
        mvc.perform(get(base + "480p_000.ts")).andExpect(status().isOk())
                .andExpect(content().contentType("video/mp2t"));
    }

    private static boolean moovBeforeMdat(Path mp4) throws Exception {
        String head = new String(Files.readAllBytes(mp4), StandardCharsets.ISO_8859_1);
        return head.indexOf("moov") >= 0 && head.indexOf("moov") < head.indexOf("mdat");
    }

    private static boolean runs(String... cmd) {
        try {
            Process p = new ProcessBuilder(List.of(cmd)).redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            return p.waitFor(2, TimeUnit.MINUTES) && p.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }
}
