package com.tufu.movie.playback.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.content.episode.repository.EpisodeRepository;
import com.tufu.movie.content.movie.entity.Movie;
import com.tufu.movie.content.movie.repository.MovieRepository;
import com.tufu.movie.playback.dto.PlaybackResponse;
import com.tufu.movie.storage.hls.HlsStatus;
import com.tufu.movie.storage.hls.VideoRendition;
import com.tufu.movie.storage.hls.VideoRenditionRepository;
import com.tufu.movie.storage.service.StorageService;
import com.tufu.movie.viewer.service.ViewerStateService;
import com.tufu.movie.watchhistory.repository.WatchHistoryRepository;

class PlaybackServiceTest {

    private static final String ID = "0f8b7c1e-2a3d-4e5f-9a8b-7c6d5e4f3a2b";
    private static final String KEY = "videos/" + ID + ".mp4";

    @TempDir
    Path dir;

    private StorageService storage;
    private VideoRenditionRepository renditions;
    private MovieRepository movies;
    private PlaybackService service;

    @BeforeEach
    void setUp() throws Exception {
        storage = new StorageService(dir.toString(), Duration.ofHours(4), "test-secret", "");
        Files.write(dir.resolve(KEY), new byte[] { 1 });
        renditions = mock(VideoRenditionRepository.class);
        movies = mock(MovieRepository.class);
        ViewerStateService viewer = mock(ViewerStateService.class);
        when(viewer.canWatch(anyLong(), any(Movie.class))).thenReturn(true);
        WatchHistoryRepository history = mock(WatchHistoryRepository.class);
        when(history.findByClient_IdAndMovie_Id(anyLong(), anyLong())).thenReturn(Optional.empty());
        service = new PlaybackService(movies, mock(EpisodeRepository.class), history, viewer, storage, renditions);
    }

    private void rendition(HlsStatus status, List<Integer> heights) {
        VideoRendition r = new VideoRendition(KEY, status);
        r.setHeightList(heights);
        when(renditions.findById(KEY)).thenReturn(Optional.of(r));
    }

    private void hlsOnDisk() throws Exception {
        Files.createDirectories(storage.hlsDir(KEY));
        Files.writeString(storage.hlsDir(KEY).resolve("master.m3u8"), "#EXTM3U\n");
    }

    @Test
    void readyHlsReturnsMasterPlaylistAndQualitiesTallestFirst() throws Exception {
        rendition(HlsStatus.READY, List.of(360, 480, 720));
        hlsOnDisk();

        PlaybackService.Source source = service.source(KEY, null);

        assertThat(source.url()).contains("/media/videos/hls/" + ID + "/").endsWith("/master.m3u8");
        assertThat(source.expiresAt()).isNotNull();
        assertThat(source.qualities()).extracting(PlaybackResponse.Quality::label)
                .containsExactly("720p", "480p", "360p");
        assertThat(source.qualities()).extracting(PlaybackResponse.Quality::height)
                .containsExactly(720, 480, 360);
        // Every rendition playlist carries the master's token (same folder prefix).
        String prefix = source.url().substring(0, source.url().lastIndexOf('/') + 1);
        assertThat(source.qualities()).allSatisfy(q -> {
            assertThat(q.url()).startsWith(prefix);
            assertThat(q.url()).endsWith("/" + q.label() + ".m3u8");
        });
    }

    @Test
    void notReadyFallsBackToSignedOriginal() throws Exception {
        hlsOnDisk();
        for (HlsStatus status : List.of(HlsStatus.PENDING, HlsStatus.PROCESSING, HlsStatus.FAILED)) {
            rendition(status, List.of());
            PlaybackService.Source source = service.source(KEY, null);
            assertThat(source.url()).contains("/media/" + KEY + "?exp=").contains("&sig=");
            assertThat(source.qualities()).isNull();
        }
    }

    @Test
    void neverTranscodedFallsBackToSignedOriginal() {
        when(renditions.findById(KEY)).thenReturn(Optional.empty());
        PlaybackService.Source source = service.source(KEY, null);
        assertThat(source.url()).contains("/media/" + KEY + "?exp=");
        assertThat(source.qualities()).isNull();
    }

    @Test
    void readyButFilesMissingFallsBackToOriginal() {
        rendition(HlsStatus.READY, List.of(360));
        PlaybackService.Source source = service.source(KEY, null);
        assertThat(source.url()).contains("/media/" + KEY + "?exp=");
    }

    @Test
    void externalUrlPassesThrough() {
        PlaybackService.Source source = service.source(null, "https://cdn.example.com/a.m3u8");
        assertThat(source.url()).isEqualTo("https://cdn.example.com/a.m3u8");
        assertThat(source.expiresAt()).isNull();
        assertThat(source.qualities()).isNull();
    }

    @Test
    void moviePlaybackReturnsMasterPlaylist() throws Exception {
        Movie movie = new Movie();
        movie.setId(7L);
        movie.setTitle("Sample");
        movie.setVideoAssetKey(KEY);
        when(movies.findByIdAndStatus(eq(7L), eq(ContentStatus.PUBLISHED))).thenReturn(Optional.of(movie));
        rendition(HlsStatus.READY, List.of(360, 720));
        hlsOnDisk();

        PlaybackResponse response = service.movie(1L, 7L);

        assertThat(response.url()).endsWith("/master.m3u8");
        assertThat(response.qualities()).hasSize(2);
        assertThat(response.positionSeconds()).isZero();
    }
}
