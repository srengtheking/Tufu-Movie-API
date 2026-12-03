package com.tufu.movie.storage.hls;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The quality ladder and the ffmpeg command that produces it. Pure functions, so the
 * command can be tested without ffmpeg installed.
 * <p>
 * Output layout (flat, so the master playlist and the variants share one folder and one
 * signed URL prefix):
 *
 * <pre>
 * master.m3u8
 * 360p.m3u8   360p_000.ts 360p_001.ts ...
 * 720p.m3u8   720p_000.ts ...
 * source.mp4  (optional) the original, remuxed with the moov atom first ("fast start")
 * </pre>
 */
public final class HlsLadder {

    /** Segment length in seconds; key frames are forced on these boundaries. */
    public static final int SEGMENT_SECONDS = 6;
    public static final String MASTER = "master.m3u8";

    /** One rendition: output height and target bitrates. */
    public record Rung(int height, int videoKbps, int audioKbps) {
        public String name() {
            return height + "p";
        }

        public String playlist() {
            return name() + ".m3u8";
        }
    }

    public static final List<Rung> LADDER = List.of(
            new Rung(360, 800, 96),
            new Rung(480, 1400, 128),
            new Rung(720, 2800, 128),
            new Rung(1080, 5000, 160));

    private HlsLadder() {
    }

    /**
     * Rungs no taller than the source, so nothing is upscaled. A source smaller than 360p
     * gets a single rung at its own (even) height.
     */
    public static List<Rung> forSource(int sourceHeight) {
        if (sourceHeight <= 0) {
            throw new IllegalArgumentException("Unknown video height");
        }
        List<Rung> rungs = LADDER.stream().filter(r -> r.height() <= sourceHeight).toList();
        if (rungs.isEmpty()) {
            int even = Math.max(2, sourceHeight - (sourceHeight % 2));
            return List.of(new Rung(even, 500, 96));
        }
        return rungs;
    }

    /**
     * One ffmpeg run that encodes every rung to HLS and, when {@code fastStartOutput} is
     * set, also stream-copies the original into it with {@code -movflags +faststart}.
     */
    public static List<String> command(String ffmpeg, Path input, Path outDir, List<Rung> rungs,
            boolean hasAudio, Path fastStartOutput) {
        String out = slashes(outDir);
        List<String> cmd = new ArrayList<>(List.of(ffmpeg, "-hide_banner", "-nostdin", "-y",
                "-loglevel", "warning", "-i", slashes(input)));

        // Split the decoded video once and scale each copy.
        StringBuilder filter = new StringBuilder("[0:v:0]split=").append(rungs.size());
        for (int i = 0; i < rungs.size(); i++) {
            filter.append("[s").append(i).append(']');
        }
        for (int i = 0; i < rungs.size(); i++) {
            filter.append(";[s").append(i).append("]scale=-2:").append(rungs.get(i).height())
                    .append(",setsar=1[v").append(i).append(']');
        }
        cmd.addAll(List.of("-filter_complex", filter.toString()));

        for (int i = 0; i < rungs.size(); i++) {
            cmd.addAll(List.of("-map", "[v" + i + "]"));
            if (hasAudio) {
                cmd.addAll(List.of("-map", "0:a:0"));
            }
        }

        cmd.addAll(List.of("-c:v", "libx264", "-preset", "veryfast", "-profile:v", "main",
                "-pix_fmt", "yuv420p", "-sc_threshold", "0",
                "-force_key_frames", "expr:gte(t,n_forced*" + SEGMENT_SECONDS + ")"));
        for (int i = 0; i < rungs.size(); i++) {
            int kbps = rungs.get(i).videoKbps();
            cmd.addAll(List.of(
                    "-b:v:" + i, kbps + "k",
                    "-maxrate:v:" + i, (kbps * 107 / 100) + "k",
                    "-bufsize:v:" + i, (kbps * 3 / 2) + "k"));
        }
        if (hasAudio) {
            cmd.addAll(List.of("-c:a", "aac", "-ac", "2"));
            for (int i = 0; i < rungs.size(); i++) {
                cmd.addAll(List.of("-b:a:" + i, rungs.get(i).audioKbps() + "k"));
            }
        }

        StringBuilder streamMap = new StringBuilder();
        for (int i = 0; i < rungs.size(); i++) {
            if (i > 0) {
                streamMap.append(' ');
            }
            streamMap.append("v:").append(i);
            if (hasAudio) {
                streamMap.append(",a:").append(i);
            }
            streamMap.append(",name:").append(rungs.get(i).name());
        }
        cmd.addAll(List.of("-max_muxing_queue_size", "1024",
                "-f", "hls",
                "-hls_time", String.valueOf(SEGMENT_SECONDS),
                "-hls_playlist_type", "vod",
                "-hls_flags", "independent_segments",
                "-hls_segment_type", "mpegts",
                "-hls_segment_filename", out + "/%v_%03d.ts",
                "-master_pl_name", MASTER,
                "-var_stream_map", streamMap.toString(),
                out + "/%v.m3u8"));

        if (fastStartOutput != null) {
            String name = fastStartOutput.getFileName().toString().toLowerCase();
            cmd.addAll(List.of("-map", "0:v:0", "-map", "0:a?", "-c", "copy",
                    "-movflags", "+faststart",
                    "-f", name.endsWith(".mov") ? "mov" : "mp4",
                    slashes(fastStartOutput)));
        }
        return cmd;
    }

    /** ffprobe call printing {@code WIDTHxHEIGHT} of the first video stream. */
    public static List<String> probeVideoCommand(String ffprobe, Path input) {
        return List.of(ffprobe, "-v", "error", "-select_streams", "v:0",
                "-show_entries", "stream=width,height", "-of", "csv=p=0:s=x", slashes(input));
    }

    /** ffprobe call printing {@code audio} when the file has an audio stream. */
    public static List<String> probeAudioCommand(String ffprobe, Path input) {
        return List.of(ffprobe, "-v", "error", "-select_streams", "a:0",
                "-show_entries", "stream=codec_type", "-of", "csv=p=0", slashes(input));
    }

    private static String slashes(Path path) {
        return path.toAbsolutePath().toString().replace('\\', '/');
    }
}
