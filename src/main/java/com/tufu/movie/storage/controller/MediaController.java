package com.tufu.movie.storage.controller;

import java.nio.file.Path;
import java.time.Duration;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tufu.movie.storage.MediaKind;
import com.tufu.movie.storage.service.StorageService;

/**
 * Serves stored media. Returning a {@link Resource} lets Spring answer HTTP
 * Range requests,
 * which video players use to seek.
 */
@RestController
@RequestMapping("/media")
public class MediaController {

    private final StorageService storageService;

    public MediaController(StorageService storageService) {
        this.storageService = storageService;
    }

    @GetMapping("/images/{fileName}")
    public ResponseEntity<Resource> image(@PathVariable String fileName) {
        Path path = storageService.resolve(MediaKind.IMAGE, fileName);
        if (path == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(MediaKind.IMAGE.contentTypeFor(extension(fileName))))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic().immutable())
                .body(new FileSystemResource(path));
    }

    @GetMapping("/videos/{fileName}")
    public ResponseEntity<Resource> video(
            @PathVariable String fileName,
            @RequestParam(required = false) Long exp,
            @RequestParam(required = false) String sig) {
        if (exp == null || !storageService.verify("videos/" + fileName, exp, sig)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        Path path = storageService.resolve(MediaKind.VIDEO, fileName);
        if (path == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(MediaKind.VIDEO.contentTypeFor(extension(fileName))))
                .cacheControl(CacheControl.noStore())
                .body(new FileSystemResource(path));
    }

    /**
     * HLS output of an uploaded video. The token ({@code exp}/{@code sig}) is part of the
     * path and covers the whole folder, so the master playlist, the variant playlists and
     * every segment open with the same token (see {@link StorageService#signedHlsUrl}).
     */
    @GetMapping("/videos/hls/{id}/{exp}/{sig}/{fileName}")
    public ResponseEntity<Resource> hls(
            @PathVariable String id,
            @PathVariable long exp,
            @PathVariable String sig,
            @PathVariable String fileName) {
        if (!storageService.verifyHls(id, exp, sig)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        Path path = storageService.resolveHls(id, fileName);
        if (path == null) {
            return ResponseEntity.notFound().build();
        }
        boolean playlist = fileName.endsWith(".m3u8");
        return ResponseEntity.ok()
                .contentType(playlist ? HLS_PLAYLIST : MPEG_TS)
                // Segments never change; playlists are tiny and re-read on each start.
                .cacheControl(playlist ? CacheControl.noStore()
                        : CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .body(new FileSystemResource(path));
    }

    static final MediaType HLS_PLAYLIST = MediaType.parseMediaType("application/vnd.apple.mpegurl");
    static final MediaType MPEG_TS = MediaType.parseMediaType("video/mp2t");

    private static String extension(String fileName) {
        return fileName.substring(fileName.lastIndexOf('.') + 1);
    }
}
