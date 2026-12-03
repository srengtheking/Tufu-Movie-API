package com.tufu.movie.storage.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import java.util.regex.Pattern;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.tufu.movie.exception.BadRequestException;
import com.tufu.movie.storage.MediaKind;
import com.tufu.movie.storage.MediaUrls;
import com.tufu.movie.storage.dto.FileUploadResponse;

/**
 * Stores uploads on the local disk under {@code app.storage.dir} and serves
 * them through
 * {@code MediaController}. Images are public. Videos are only reachable through
 * signed URLs
 * that expire, which the playback endpoints hand out after checking the
 * viewer's access.
 * <p>
 * To move to S3/R2/GCS + CDN later, keep this class's public methods and swap
 * the disk
 * calls for the object-store SDK and the CDN's URL signing.
 */
@Service
public class StorageService {

    private static final Logger log = LoggerFactory.getLogger(StorageService.class);
    private static final Pattern FILE_NAME = Pattern.compile("^[a-f0-9-]{36}\\.[a-z0-9]{2,5}$");
    private static final Pattern KEY = Pattern.compile("^(images|videos)/[a-f0-9-]{36}\\.[a-z0-9]{2,5}$");
    private static final Pattern HLS_ID = Pattern.compile("^[a-f0-9-]{36}$");
    /** Files an HLS folder may serve: playlists and MPEG-TS segments. */
    private static final Pattern HLS_FILE = Pattern.compile("^(master|\\d{3,4}p)\\.m3u8$|^\\d{3,4}p_\\d{3,6}\\.ts$");
    /** HLS output lives in {@code videos/hls/<uuid>/}, next to the original upload. */
    private static final String HLS_FOLDER = "hls";

    private final Path root;
    private final Duration playbackTtl;
    private final byte[] signingKey;

    public StorageService(
            @Value("${app.storage.dir:./storage}") String dir,
            @Value("${app.storage.playback-url-ttl:4h}") Duration playbackTtl,
            @Value("${app.storage.signing-secret:}") String signingSecret,
            @Value("${app.jwt.secret:}") String jwtSecret) throws IOException {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        this.playbackTtl = playbackTtl;
        for (MediaKind kind : MediaKind.values()) {
            Files.createDirectories(root.resolve(kind.folder()));
        }
        String secret = !isBlank(signingSecret) ? signingSecret : jwtSecret;
        if (isBlank(secret)) {
            log.warn("No STORAGE_SIGNING_SECRET or JWT_SECRET; signed video URLs reset on restart.");
            this.signingKey = new byte[32];
            new SecureRandom().nextBytes(signingKey);
        } else {
            this.signingKey = ("media:" + secret).getBytes(StandardCharsets.UTF_8);
        }
        log.info("Media storage: {}", root);
    }

    public FileUploadResponse store(MultipartFile file, MediaKind kind) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Choose a file to upload");
        }
        String extension = kind.extensionFor(file.getContentType());
        if (extension == null) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, kind == MediaKind.IMAGE
                    ? "Upload a JPEG, PNG, WebP or GIF image"
                    : "Upload an MP4, WebM or MOV video");
        }
        if (file.getSize() > kind.maxBytes()) {
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE,
                    "The file is larger than " + (kind.maxBytes() / (1024 * 1024)) + " MB");
        }

        String key = kind.folder() + "/" + UUID.randomUUID() + "." + extension;
        Path target = root.resolve(key);
        Path temp = target.resolveSibling(target.getFileName() + ".part");
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) {
                // best effort
            }
            log.error("Failed to store upload {}", key, e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the file");
        }

        String path = "/media/" + key;
        String url = kind == MediaKind.IMAGE ? MediaUrls.toAbsolute(path) : signedUrl(key);
        return new FileUploadResponse(key, kind == MediaKind.IMAGE ? path : null, url,
                kind.contentTypeFor(extension), file.getSize(), null);
    }

    /**
     * Resolves a served file; null when the name is malformed or the file is
     * missing.
     */
    public Path resolve(MediaKind kind, String fileName) {
        if (kind == null || fileName == null || !FILE_NAME.matcher(fileName).matches()) {
            return null;
        }
        Path path = root.resolve(kind.folder()).resolve(fileName).normalize();
        if (!path.startsWith(root) || !Files.isRegularFile(path)) {
            return null;
        }
        return path;
    }

    public boolean exists(String key) {
        if (key == null || !KEY.matcher(key).matches()) {
            return false;
        }
        String[] parts = key.split("/", 2);
        return resolve(MediaKind.fromFolder(parts[0]), parts[1]) != null;
    }

    public static boolean isValidKey(String key) {
        return key != null && KEY.matcher(key).matches();
    }

    public Instant playbackExpiry() {
        return Instant.now().plus(playbackTtl);
    }

    /** A URL for a stored video that stops working after the playback TTL. */
    public String signedUrl(String key) {
        return signedUrl(key, playbackExpiry());
    }

    public String signedUrl(String key, Instant expiresAt) {
        long exp = expiresAt.getEpochSecond();
        return MediaUrls.toAbsolute("/media/" + key + "?exp=" + exp + "&sig=" + sign(key, exp));
    }

    public boolean verify(String key, long exp, String signature) {
        if (signature == null || Instant.now().getEpochSecond() > exp) {
            return false;
        }
        return MessageDigest.isEqual(
                sign(key, exp).getBytes(StandardCharsets.US_ASCII),
                signature.getBytes(StandardCharsets.US_ASCII));
    }

    // ---- Uploaded originals and their HLS output ----

    /** The stored file behind a video key, or null when the key is invalid or the file is gone. */
    public Path videoPath(String key) {
        if (key == null || !key.startsWith(MediaKind.VIDEO.folder() + "/") || !KEY.matcher(key).matches()) {
            return null;
        }
        return resolve(MediaKind.VIDEO, key.substring(key.indexOf('/') + 1));
    }

    /** {@code videos/<uuid>.mp4} → {@code <uuid>}; null for anything else. */
    public static String hlsId(String videoKey) {
        if (videoKey == null || !videoKey.startsWith(MediaKind.VIDEO.folder() + "/") || !KEY.matcher(videoKey).matches()) {
            return null;
        }
        String fileName = videoKey.substring(videoKey.indexOf('/') + 1);
        return fileName.substring(0, fileName.indexOf('.'));
    }

    /** Folder holding a video's HLS output ({@code master.m3u8}, variants, segments). */
    public Path hlsDir(String videoKey) {
        String id = hlsId(videoKey);
        if (id == null) {
            throw new IllegalArgumentException("Not a video key: " + videoKey);
        }
        return root.resolve(MediaKind.VIDEO.folder()).resolve(HLS_FOLDER).resolve(id);
    }

    public boolean hlsReady(String videoKey) {
        return hlsId(videoKey) != null && Files.isRegularFile(hlsDir(videoKey).resolve("master.m3u8"));
    }

    /** Resolves a served HLS file; null when a name is malformed or the file is missing. */
    public Path resolveHls(String id, String fileName) {
        if (id == null || fileName == null || !HLS_ID.matcher(id).matches() || !HLS_FILE.matcher(fileName).matches()) {
            return null;
        }
        Path dir = root.resolve(MediaKind.VIDEO.folder()).resolve(HLS_FOLDER);
        Path path = dir.resolve(id).resolve(fileName).normalize();
        if (!path.startsWith(dir) || !Files.isRegularFile(path)) {
            return null;
        }
        return path;
    }

    /**
     * Signed URL of a file in a video's HLS folder:
     * {@code /media/videos/hls/<uuid>/<exp>/<sig>/<file>}.
     * <p>
     * The signature covers the whole folder and sits in the path, not the query string,
     * so the relative URIs inside the playlists ({@code 720p.m3u8}, {@code 720p_004.ts})
     * resolve to URLs that carry the same token. Players drop the query string when
     * resolving relative URIs, which is why the plain-file scheme
     * ({@code ?exp=&sig=}) is not used here.
     */
    public String signedHlsUrl(String videoKey, String fileName, Instant expiresAt) {
        String id = hlsId(videoKey);
        if (id == null) {
            throw new IllegalArgumentException("Not a video key: " + videoKey);
        }
        long exp = expiresAt.getEpochSecond();
        return MediaUrls.toAbsolute("/media/videos/" + HLS_FOLDER + "/" + id + "/" + exp + "/"
                + sign(hlsSigningKey(id), exp) + "/" + fileName);
    }

    /** Checks a token from {@link #signedHlsUrl}; valid for every file in that video's folder. */
    public boolean verifyHls(String id, long exp, String signature) {
        return id != null && HLS_ID.matcher(id).matches() && verify(hlsSigningKey(id), exp, signature);
    }

    /** Distinct from any file key, so a file token can't open a folder and vice versa. */
    private static String hlsSigningKey(String id) {
        return MediaKind.VIDEO.folder() + "/" + HLS_FOLDER + "/" + id + "/";
    }

    private String sign(String key, long exp) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingKey, "HmacSHA256"));
            byte[] digest = mac.doFinal((key + "\n" + exp).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
