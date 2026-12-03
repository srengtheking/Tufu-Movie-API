package com.tufu.movie.storage.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.tufu.movie.storage.MediaKind;
import com.tufu.movie.storage.dto.FileUploadResponse;
import com.tufu.movie.storage.dto.HlsStatusResponse;
import com.tufu.movie.storage.hls.HlsTranscoder;
import com.tufu.movie.storage.hls.VideoRendition;
import com.tufu.movie.storage.service.StorageService;

@RestController
@RequestMapping("/admin/uploads")
@PreAuthorize("hasAuthority('CONTENT_MANAGE')")
public class AdminUploadController {

    private final StorageService storageService;
    private final HlsTranscoder transcoder;

    public AdminUploadController(StorageService storageService, HlsTranscoder transcoder) {
        this.storageService = storageService;
        this.transcoder = transcoder;
    }

    /**
     * Multipart upload: {@code file} plus {@code kind} = IMAGE or VIDEO. Videos are queued
     * for HLS transcoding straight away; poll {@code GET /admin/uploads/videos/{file}/hls}.
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileUploadResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("kind") MediaKind kind) {
        FileUploadResponse stored = storageService.store(file, kind);
        if (kind == MediaKind.VIDEO) {
            VideoRendition queued = transcoder.submit(stored.key());
            stored = stored.withProcessing(queued == null ? null : queued.getStatus());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(stored);
    }

    /** HLS transcode status of an uploaded video ({@code fileName} as in its key, e.g. {@code uuid.mp4}). */
    @GetMapping("/videos/{fileName}/hls")
    public HlsStatusResponse hlsStatus(@PathVariable String fileName) {
        String key = MediaKind.VIDEO.folder() + "/" + fileName;
        return HlsStatusResponse.of(key, transcoder.status(key));
    }

    /**
     * (Re)runs the HLS transcode, e.g. after a failure, after installing ffmpeg, or for
     * videos uploaded before transcoding existed.
     */
    @PostMapping("/videos/{fileName}/hls")
    public ResponseEntity<HlsStatusResponse> transcode(@PathVariable String fileName) {
        String key = MediaKind.VIDEO.folder() + "/" + fileName;
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(HlsStatusResponse.of(key, transcoder.submit(key)));
    }
}
