package com.tufu.movie.storage.hls;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import com.tufu.movie.exception.BadRequestException;
import com.tufu.movie.storage.service.StorageService;

import jakarta.annotation.PreDestroy;

/**
 * Turns an uploaded video into an HLS ladder (360p/480p/720p/1080p, as far as the source
 * allows) plus {@code master.m3u8}, in the background, and in the same ffmpeg run rewrites
 * the original MP4/MOV with its moov atom first ("fast start").
 * <p>
 * Needs {@code ffmpeg} and {@code ffprobe}. They are looked up on the PATH unless
 * {@code FFMPEG_PATH}/{@code FFPROBE_PATH} are set. The Docker image installs them; on
 * Windows run {@code winget install Gyan.FFmpeg} and restart the API. Without ffmpeg the
 * job is marked FAILED and playback keeps serving the original file; after installing,
 * a restart re-queues those jobs.
 */
@Service
public class HlsTranscoder {

    private static final Logger log = LoggerFactory.getLogger(HlsTranscoder.class);
    static final String FFMPEG_MISSING = "ffmpeg not found";
    private static final Pattern SIZE = Pattern.compile("(\\d+)x(\\d+)");

    private final VideoRenditionRepository repository;
    private final StorageService storage;
    private final boolean enabled;
    private final String ffmpeg;
    private final String ffprobe;
    private final Duration timeout;
    private final ExecutorService executor;
    private final Set<String> inFlight = ConcurrentHashMap.newKeySet();

    public HlsTranscoder(
            VideoRenditionRepository repository,
            StorageService storage,
            @Value("${app.transcode.enabled:true}") boolean enabled,
            @Value("${app.transcode.ffmpeg:ffmpeg}") String ffmpeg,
            @Value("${app.transcode.ffprobe:ffprobe}") String ffprobe,
            @Value("${app.transcode.concurrency:1}") int concurrency,
            @Value("${app.transcode.timeout:6h}") Duration timeout) {
        this.repository = repository;
        this.storage = storage;
        this.enabled = enabled;
        this.ffmpeg = ffmpeg;
        this.ffprobe = ffprobe;
        this.timeout = timeout;
        AtomicInteger n = new AtomicInteger();
        this.executor = Executors.newFixedThreadPool(Math.max(1, concurrency), r -> {
            Thread t = new Thread(r, "hls-transcode-" + n.incrementAndGet());
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        });
    }

    /**
     * Queues (or re-queues) transcoding of an uploaded video. Returns the row as saved, or
     * null when transcoding is turned off.
     */
    public VideoRendition submit(String videoKey) {
        if (storage.videoPath(videoKey) == null) {
            throw new BadRequestException("The uploaded video was not found. Upload it again.");
        }
        if (!enabled) {
            return null;
        }
        if (!inFlight.add(videoKey)) {
            return repository.findById(videoKey).orElse(null);
        }
        VideoRendition rendition = repository.findById(videoKey)
                .orElseGet(() -> new VideoRendition(videoKey, HlsStatus.PENDING));
        rendition.setStatus(HlsStatus.PENDING);
        rendition.setError(null);
        VideoRendition saved = repository.save(rendition);
        try {
            executor.execute(() -> {
                try {
                    run(videoKey);
                } finally {
                    inFlight.remove(videoKey);
                }
            });
        } catch (RuntimeException rejected) {
            inFlight.remove(videoKey);
            throw rejected;
        }
        return saved;
    }

    public VideoRendition status(String videoKey) {
        return repository.findById(videoKey).orElse(null);
    }

    /** Picks up jobs a restart interrupted, and ones that failed only because ffmpeg was missing. */
    @EventListener(ApplicationReadyEvent.class)
    public void resumePending() {
        if (!enabled) {
            return;
        }
        if (!ffmpegAvailable()) {
            log.warn("ffmpeg was not found ('{}'). Uploaded videos will play as the original file only, "
                    + "without adaptive HLS. Install it (Windows: winget install Gyan.FFmpeg, "
                    + "Debian/Ubuntu: apt-get install ffmpeg) or set FFMPEG_PATH/FFPROBE_PATH, then restart.",
                    ffmpeg);
            return;
        }
        for (VideoRendition r : repository.findByStatusIn(List.of(HlsStatus.PENDING, HlsStatus.PROCESSING,
                HlsStatus.FAILED))) {
            boolean retry = r.getStatus() != HlsStatus.FAILED
                    || (r.getError() != null && r.getError().startsWith(FFMPEG_MISSING));
            if (retry && storage.videoPath(r.getAssetKey()) != null) {
                log.info("Re-queueing HLS transcode of {}", r.getAssetKey());
                submit(r.getAssetKey());
            }
        }
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }

    // ---- The job ----

    void run(String videoKey) {
        Path finalDir = storage.hlsDir(videoKey);
        Path work = finalDir.resolveSibling(finalDir.getFileName() + ".tmp");
        try {
            mark(videoKey, HlsStatus.PROCESSING, null, null);
            if (!ffmpegAvailable()) {
                throw new TranscodeException(FFMPEG_MISSING + " ('" + ffmpeg + "'). Install it "
                        + "(Windows: winget install Gyan.FFmpeg) or set FFMPEG_PATH, then restart the API.");
            }
            Path input = storage.videoPath(videoKey);
            if (input == null) {
                throw new TranscodeException("The original upload is missing");
            }

            int height = probeHeight(input);
            boolean hasAudio = probeHasAudio(input);
            List<HlsLadder.Rung> rungs = HlsLadder.forSource(height);
            String ext = videoKey.substring(videoKey.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
            Path fastStart = ext.equals("mp4") || ext.equals("mov") ? work.resolve("source." + ext) : null;

            long started = System.nanoTime();
            log.info("HLS transcode of {} started: source {}p, renditions {}", videoKey, height,
                    rungs.stream().map(HlsLadder.Rung::name).toList());
            int exit = encode(input, work, rungs, hasAudio, fastStart);
            if (exit != 0 && fastStart != null) {
                // The stream copy can fail on codecs the container won't take; don't lose HLS over it.
                log.warn("ffmpeg failed with the fast-start output for {}; retrying HLS only", videoKey);
                fastStart = null;
                exit = encode(input, work, rungs, hasAudio, null);
            }
            if (exit != 0) {
                throw new TranscodeException("ffmpeg exited with " + exit + ": " + tail(work.resolve("ffmpeg.log")));
            }
            if (!Files.isRegularFile(work.resolve(HlsLadder.MASTER))) {
                throw new TranscodeException("ffmpeg finished without writing " + HlsLadder.MASTER);
            }

            if (fastStart != null && Files.isRegularFile(fastStart) && Files.size(fastStart) > 0) {
                replaceOriginal(fastStart, input);
            }
            Files.deleteIfExists(work.resolve("ffmpeg.log"));
            deleteTree(finalDir);
            Files.move(work, finalDir, StandardCopyOption.ATOMIC_MOVE);

            mark(videoKey, HlsStatus.READY, rungs.stream().map(HlsLadder.Rung::height).toList(), null);
            log.info("HLS transcode of {} ready in {}s", videoKey,
                    Duration.ofNanos(System.nanoTime() - started).toSeconds());
        } catch (Exception e) {
            String message = e instanceof TranscodeException ? e.getMessage() : e.toString();
            log.error("HLS transcode of {} failed: {}", videoKey, message);
            mark(videoKey, HlsStatus.FAILED, null, message);
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
        } finally {
            try {
                deleteTree(work);
            } catch (IOException ignored) {
                // best effort
            }
        }
    }

    private int encode(Path input, Path work, List<HlsLadder.Rung> rungs, boolean hasAudio, Path fastStart)
            throws IOException, InterruptedException {
        deleteTree(work);
        Files.createDirectories(work);
        List<String> cmd = HlsLadder.command(ffmpeg, input, work, rungs, hasAudio, fastStart);
        Process process = new ProcessBuilder(cmd)
                .redirectErrorStream(true)
                .redirectOutput(work.resolve("ffmpeg.log").toFile())
                .start();
        if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
            process.destroyForcibly();
            throw new TranscodeException("ffmpeg took longer than " + timeout);
        }
        return process.exitValue();
    }

    /** Swaps in the fast-start copy. A player holding the file open (Windows) just keeps the old one. */
    private static void replaceOriginal(Path fastStart, Path original) {
        try {
            Files.move(fastStart, original, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            log.warn("Could not replace {} with its fast-start copy ({}); keeping the original", original,
                    e.toString());
        }
    }

    private int probeHeight(Path input) throws IOException, InterruptedException {
        String out = capture(HlsLadder.probeVideoCommand(ffprobe, input));
        Matcher m = SIZE.matcher(out);
        if (!m.find()) {
            throw new TranscodeException("No video stream found");
        }
        return Integer.parseInt(m.group(2));
    }

    private boolean probeHasAudio(Path input) throws IOException, InterruptedException {
        return capture(HlsLadder.probeAudioCommand(ffprobe, input)).contains("audio");
    }

    private String capture(List<String> cmd) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (!process.waitFor(2, TimeUnit.MINUTES)) {
            process.destroyForcibly();
            throw new TranscodeException("ffprobe timed out");
        }
        if (process.exitValue() != 0) {
            throw new TranscodeException("ffprobe could not read the video (exit " + process.exitValue() + ")");
        }
        return out;
    }

    boolean ffmpegAvailable() {
        try {
            Process process = new ProcessBuilder(ffmpeg, "-version")
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .start();
            return process.waitFor(20, TimeUnit.SECONDS) && process.exitValue() == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private void mark(String videoKey, HlsStatus status, List<Integer> heights, String error) {
        VideoRendition r = repository.findById(videoKey).orElseGet(() -> new VideoRendition(videoKey, status));
        r.setStatus(status);
        r.setHeightList(heights);
        r.setError(error == null ? null : error.length() > 1000 ? error.substring(0, 1000) : error);
        repository.save(r);
    }

    private static String tail(Path logFile) {
        try {
            String text = Files.readString(logFile, StandardCharsets.UTF_8).strip();
            return text.length() > 600 ? "..." + text.substring(text.length() - 600) : text;
        } catch (IOException e) {
            return "(no log)";
        }
    }

    private static void deleteTree(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(dir)) {
            for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(p);
            }
        }
    }

    private static final class TranscodeException extends IOException {
        TranscodeException(String message) {
            super(message);
        }
    }
}
