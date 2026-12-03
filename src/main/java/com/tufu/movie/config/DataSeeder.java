package com.tufu.movie.config;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.tufu.movie.security.token.Tokens;
import com.tufu.movie.authorization.permission.PermissionCodes;
import com.tufu.movie.authorization.permission.entity.Permission;
import com.tufu.movie.authorization.permission.repository.PermissionRepository;
import com.tufu.movie.authorization.role.entity.Role;
import com.tufu.movie.authorization.role.repository.RoleRepository;
import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.content.episode.entity.Episode;
import com.tufu.movie.content.episode.repository.EpisodeRepository;
import com.tufu.movie.content.genre.entity.Genre;
import com.tufu.movie.content.genre.repository.GenreRepository;
import com.tufu.movie.content.movie.entity.Movie;
import com.tufu.movie.content.movie.repository.MovieRepository;
import com.tufu.movie.content.season.entity.Season;
import com.tufu.movie.content.season.repository.SeasonRepository;
import com.tufu.movie.content.series.entity.Series;
import com.tufu.movie.content.series.repository.SeriesRepository;
import com.tufu.movie.users.entity.User;
import com.tufu.movie.users.repository.UserRepository;
import com.tufu.movie.wallet.entity.CoinPackage;
import com.tufu.movie.wallet.repository.CoinPackageRepository;

/**
 * Runs at startup and only ever adds what is missing:
 * <ul>
 * <li>permission codes the code checks, granted to the "Admin" role when first created;</li>
 * <li>a first staff account when the users table is empty;</li>
 * <li>demo genres, coin packs and titles when those tables are empty and
 * {@code app.seed.sample-content} is true.</li>
 * </ul>
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final String ADMIN_ROLE = "Admin";
    private static final String SAMPLE_VIDEO = "https://flutter.github.io/assets-for-api-docs/assets/videos/butterfly.mp4";
    private static final String SAMPLE_VIDEO_2 = "https://flutter.github.io/assets-for-api-docs/assets/videos/bee.mp4";

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final GenreRepository genreRepository;
    private final MovieRepository movieRepository;
    private final SeriesRepository seriesRepository;
    private final SeasonRepository seasonRepository;
    private final EpisodeRepository episodeRepository;
    private final CoinPackageRepository coinPackageRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminEmail;
    private final String adminPassword;
    private final boolean sampleContent;

    public DataSeeder(
            PermissionRepository permissionRepository,
            RoleRepository roleRepository,
            UserRepository userRepository,
            GenreRepository genreRepository,
            MovieRepository movieRepository,
            SeriesRepository seriesRepository,
            SeasonRepository seasonRepository,
            EpisodeRepository episodeRepository,
            CoinPackageRepository coinPackageRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.seed.admin-username:admin}") String adminUsername,
            @Value("${app.seed.admin-email:admin@tufu.local}") String adminEmail,
            @Value("${app.seed.admin-password:}") String adminPassword,
            @Value("${app.seed.sample-content:false}") boolean sampleContent) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.genreRepository = genreRepository;
        this.movieRepository = movieRepository;
        this.seriesRepository = seriesRepository;
        this.seasonRepository = seasonRepository;
        this.episodeRepository = episodeRepository;
        this.coinPackageRepository = coinPackageRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.sampleContent = sampleContent;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Role adminRole = seedPermissions();
        seedAdminUser(adminRole);
        if (sampleContent) {
            Map<String, Genre> genres = seedGenres();
            seedCoinPackages();
            seedTitles(genres);
        }
    }

    private Role seedPermissions() {
        Role adminRole = roleRepository.findAll().stream()
                .filter(r -> ADMIN_ROLE.equalsIgnoreCase(r.getName()))
                .findFirst()
                .orElseGet(() -> {
                    Role role = new Role();
                    role.setName(ADMIN_ROLE);
                    role.setDescription("Full access");
                    log.info("Created role {}", ADMIN_ROLE);
                    return roleRepository.save(role);
                });

        Set<String> existing = new LinkedHashSet<>();
        permissionRepository.findAll().forEach(p -> existing.add(p.getCode()));
        for (String[] def : PermissionCodes.ALL) {
            if (existing.contains(def[0])) {
                continue;
            }
            Permission permission = permissionRepository.save(new Permission(null, def[1], def[0], def[2], def[3]));
            adminRole.getPermissions().add(permission);
            log.info("Created permission {} and granted it to {}", def[0], adminRole.getName());
        }
        return adminRole;
    }

    private void seedAdminUser(Role adminRole) {
        if (userRepository.count() > 0) {
            return;
        }
        String password = adminPassword;
        boolean generated = password == null || password.isBlank();
        if (generated) {
            password = Tokens.random().substring(0, 16);
        }
        User user = new User();
        user.setUsername(adminUsername);
        user.setEmail(adminEmail);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(adminRole);
        user.setIsDelete(false);
        user.setIsLocked(false);
        user.setEnable(true);
        user.setFailedLogin(0L);
        user.setCreateDate(LocalDate.now());
        user.setLastDateUpdatePassword(LocalDate.now());
        userRepository.save(user);
        if (generated) {
            log.warn("Created first admin '{}' with generated password: {}  (set ADMIN_PASSWORD to choose one)",
                    adminUsername, password);
        } else {
            log.info("Created first admin '{}'", adminUsername);
        }
    }

    private Map<String, Genre> seedGenres() {
        Map<String, Genre> byName = new HashMap<>();
        if (genreRepository.count() == 0) {
            for (String name : List.of("Action", "Adventure", "Comedy", "Drama", "Fantasy", "Mystery",
                    "Romance", "Sci-Fi", "Thriller")) {
                Genre genre = new Genre();
                genre.setName(name);
                genre.setSlug(name.toLowerCase().replace(' ', '-'));
                genreRepository.save(genre);
            }
            log.info("Seeded genres");
        }
        genreRepository.findAll().forEach(g -> byName.put(g.getName(), g));
        return byName;
    }

    private void seedCoinPackages() {
        if (coinPackageRepository.count() > 0) {
            return;
        }
        int order = 0;
        for (long[] p : new long[][] {{100, 0, 99}, {300, 20, 299}, {500, 60, 499}, {1000, 150, 999}}) {
            CoinPackage pack = new CoinPackage();
            pack.setName(p[0] + " coins");
            pack.setCoins((int) p[0]);
            pack.setBonusCoins((int) p[1]);
            pack.setPriceCents(p[2]);
            pack.setCurrency("USD");
            pack.setSortOrder(order++);
            coinPackageRepository.save(pack);
        }
        log.info("Seeded coin packages");
    }

    private void seedTitles(Map<String, Genre> genres) {
        if (movieRepository.count() == 0) {
            Object[][] movies = {
                    {"The Last Horizon", 2025, 128, "16+", 8.7, "Sci-Fi", 120, true,
                            "When the stars begin to disappear, a fearless pilot and her crew set out on a last-chance mission beyond the known universe."},
                    {"Midnight in Kyoto", 2024, 112, "13+", 7.9, "Drama", 0, false,
                            "Two strangers share one sleepless night in Kyoto, and one night can change everything."},
                    {"Wild Frontier", 2025, 121, "13+", 8.1, "Adventure", 80, false,
                            "The greatest journey is the one you never planned."},
                    {"Glass Kingdom", 2023, 134, "13+", 8.3, "Fantasy", 60, false,
                            "An heir to a shattered throne learns that some crowns are made to be broken."},
                    {"The Deep", 2024, 104, "16+", 7.6, "Thriller", 0, false,
                            "A salvage crew discovers the truth is waiting below."},
                    {"Sunday Best", 2025, 96, "All", 7.2, "Comedy", 0, false,
                            "A perfectly imperfect family tries to survive one Sunday lunch."},
                    {"Redline", 2025, 109, "16+", 7.8, "Action", 150, false,
                            "One final race. No second chances."},
                    {"Paper Moons", 2024, 101, "13+", 7.4, "Romance", 0, false,
                            "Love finds its own orbit."},
                    {"The Quiet Hour", 2022, 115, "16+", 8.0, "Mystery", 40, false,
                            "Every small town has a secret, and every clock in this one stops at 3 a.m."},
            };
            Instant now = Instant.now();
            int i = 0;
            for (Object[] m : movies) {
                Movie movie = new Movie();
                movie.setTitle((String) m[0]);
                movie.setReleaseYear((Integer) m[1]);
                movie.setDurationMinutes((Integer) m[2]);
                movie.setAgeRating((String) m[3]);
                movie.setRating((Double) m[4]);
                Genre genre = genres.get((String) m[5]);
                if (genre != null) {
                    movie.getGenres().add(genre);
                }
                movie.setPrice((Integer) m[6]);
                movie.setFeatured((Boolean) m[7]);
                movie.setDescription((String) m[8]);
                movie.setVideoUrl(i % 2 == 0 ? SAMPLE_VIDEO : SAMPLE_VIDEO_2);
                movie.setStatus(ContentStatus.PUBLISHED);
                movie.setPublishedAt(now.minusSeconds(3600L * i++));
                movieRepository.save(movie);
            }
            log.info("Seeded {} sample movies", movies.length);
        }

        if (seriesRepository.count() == 0) {
            seedSeries("Northern Lights", 2025, "13+", 8.4, "Adventure", 0,
                    "A team of researchers above the Arctic Circle chase a light that should not exist.", genres);
            seedSeries("After the Storm", 2023, "16+", 8.2, "Drama", 150,
                    "When a hurricane flattens their town, three families have to decide what is worth rebuilding.", genres);
            log.info("Seeded sample series");
        }
    }

    private void seedSeries(String title, int year, String age, double rating, String genreName, int price,
            String description, Map<String, Genre> genres) {
        Series series = new Series();
        series.setTitle(title);
        series.setReleaseYear(year);
        series.setAgeRating(age);
        series.setRating(rating);
        series.setPrice(price);
        series.setDescription(description);
        Genre genre = genres.get(genreName);
        if (genre != null) {
            series.getGenres().add(genre);
        }
        series.setStatus(ContentStatus.PUBLISHED);
        series.setPublishedAt(Instant.now());
        series = seriesRepository.save(series);

        for (int s = 1; s <= 2; s++) {
            Season season = new Season();
            season.setSeries(series);
            season.setSeasonNumber(s);
            season.setTitle("Season " + s);
            season = seasonRepository.save(season);
            for (int e = 1; e <= 3; e++) {
                Episode episode = new Episode();
                episode.setSeason(season);
                episode.setEpisodeNumber(e);
                episode.setTitle("Episode " + e);
                episode.setDurationMinutes(42 + e);
                episode.setVideoUrl(e % 2 == 0 ? SAMPLE_VIDEO_2 : SAMPLE_VIDEO);
                episode.setStatus(ContentStatus.PUBLISHED);
                episodeRepository.save(episode);
            }
        }
    }
}
