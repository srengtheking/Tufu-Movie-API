package com.tufu.movie.storage.hls;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

class HlsLadderTest {

    private static List<Integer> heights(int source) {
        return HlsLadder.forSource(source).stream().map(HlsLadder.Rung::height).toList();
    }

    @Test
    void ladderNeverUpscales() {
        assertThat(heights(2160)).containsExactly(360, 480, 720, 1080);
        assertThat(heights(1080)).containsExactly(360, 480, 720, 1080);
        assertThat(heights(720)).containsExactly(360, 480, 720);
        assertThat(heights(540)).containsExactly(360, 480);
        assertThat(heights(360)).containsExactly(360);
    }

    @Test
    void tinySourceGetsOneRungAtItsOwnEvenHeight() {
        assertThat(heights(241)).containsExactly(240);
        assertThatThrownBy(() -> HlsLadder.forSource(0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void commandEncodesEveryRungWithAudioAndWritesFastStartCopy() {
        List<String> cmd = HlsLadder.command("ffmpeg", Path.of("in.mp4"), Path.of("out"),
                HlsLadder.forSource(720), true, Path.of("out", "source.mp4"));
        String joined = String.join(" ", cmd);

        assertThat(cmd.get(0)).isEqualTo("ffmpeg");
        assertThat(joined).contains("split=3[s0][s1][s2]", "[s2]scale=-2:720", "-b:v:2 2800k", "-c:a aac");
        assertThat(cmd).containsSequence("-var_stream_map", "v:0,a:0,name:360p v:1,a:1,name:480p v:2,a:2,name:720p");
        assertThat(cmd).containsSequence("-master_pl_name", "master.m3u8");
        assertThat(cmd).containsSequence("-hls_playlist_type", "vod");
        assertThat(cmd.stream().filter(a -> a.equals("0:a:0")).count()).isEqualTo(3);
        assertThat(cmd.get(cmd.indexOf("-hls_segment_filename") + 1)).endsWith("/out/%v_%03d.ts");
        // Second output: stream copy of the original with the moov atom first.
        assertThat(cmd).containsSequence("-c", "copy", "-movflags", "+faststart", "-f", "mp4");
        assertThat(cmd.get(cmd.size() - 1)).endsWith("/out/source.mp4");
        assertThat(cmd).noneMatch(a -> a.contains("\\"));
    }

    @Test
    void commandWithoutAudioOrFastStart() {
        List<String> cmd = HlsLadder.command("ffmpeg", Path.of("in.webm"), Path.of("out"),
                HlsLadder.forSource(480), false, null);

        assertThat(cmd).containsSequence("-var_stream_map", "v:0,name:360p v:1,name:480p");
        assertThat(cmd).doesNotContain("0:a:0", "-c:a", "+faststart");
        assertThat(cmd.get(cmd.size() - 1)).endsWith("/out/%v.m3u8");
    }
}
