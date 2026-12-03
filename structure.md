
tufu-movie-api/
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── tufu/
│   │   │           └── movie/
│   │   │               │
│   │   │               ├── TufuMovieApplication.java
│   │   │               │
│   │   │               ├── config/
│   │   │               │   ├── SecurityConfig.java
│   │   │               │   ├── CorsConfig.java
│   │   │               │   ├── WebConfig.java
│   │   │               │   └── OpenApiConfig.java
│   │   │               │
│   │   │               ├── common/
│   │   │               │   ├── exception/
│   │   │               │   │   ├── GlobalExceptionHandler.java
│   │   │               │   │   ├── ResourceNotFoundException.java
│   │   │               │   │   ├── BadRequestException.java
│   │   │               │   │   └── UnauthorizedException.java
│   │   │               │   │
│   │   │               │   ├── response/
│   │   │               │   │   ├── ApiResponse.java
│   │   │               │   │   └── PageResponse.java
│   │   │               │   │
│   │   │               │   ├── constant/
│   │   │               │   │   └── AppConstants.java
│   │   │               │   │
│   │   │               │   └── util/
│   │   │               │       └── DateTimeUtil.java
│   │   │               │
│   │   │               ├── security/
│   │   │               │   ├── JwtService.java
│   │   │               │   ├── JwtAuthenticationFilter.java
│   │   │               │   ├── CustomUserDetailsService.java
│   │   │               │   └── CustomUserDetails.java
│   │   │               │
│   │   │               ├── auth/
│   │   │               │   ├── controller/
│   │   │               │   │   └── AuthController.java
│   │   │               │   ├── service/
│   │   │               │   │   └── AuthService.java
│   │   │               │   └── dto/
│   │   │               │       ├── RegisterRequest.java
│   │   │               │       ├── LoginRequest.java
│   │   │               │       ├── SocialLoginRequest.java
│   │   │               │       ├── AuthResponse.java
│   │   │               │       └── RefreshTokenRequest.java
│   │   │               │
│   │   │               ├── client/
│   │   │               │   ├── controller/
│   │   │               │   │   └── ClientController.java
│   │   │               │   ├── service/
│   │   │               │   │   └── ClientService.java
│   │   │               │   ├── repository/
│   │   │               │   │   └── ClientRepository.java
│   │   │               │   ├── entity/
│   │   │               │   │   └── Client.java
│   │   │               │   └── dto/
│   │   │               │       ├── ClientRequest.java
│   │   │               │       ├── ClientResponse.java
│   │   │               │       └── ClientUpdateRequest.java
│   │   │               │
│   │   │               ├── client_social_account/
│   │   │               │   ├── controller/
│   │   │               │   │   └── ClientSocialAccountController.java
│   │   │               │   ├── service/
│   │   │               │   │   └── ClientSocialAccountService.java
│   │   │               │   ├── repository/
│   │   │               │   │   └── ClientSocialAccountRepository.java
│   │   │               │   ├── entity/
│   │   │               │   │   └── ClientSocialAccount.java
│   │   │               │   ├── enums/
│   │   │               │   │   └── SocialProvider.java
│   │   │               │   └── dto/
│   │   │               │       ├── SocialAccountRequest.java
│   │   │               │       └── SocialAccountResponse.java
│   │   │               │
│   │   │               ├── user/
│   │   │               │   ├── controller/
│   │   │               │   │   └── UserController.java
│   │   │               │   ├── service/
│   │   │               │   │   └── UserService.java
│   │   │               │   ├── repository/
│   │   │               │   │   └── UserRepository.java
│   │   │               │   ├── entity/
│   │   │               │   │   └── User.java
│   │   │               │   └── dto/
│   │   │               │       ├── UserRequest.java
│   │   │               │       └── UserResponse.java
│   │   │               │
│   │   │               ├── role/
│   │   │               │   ├── controller/
│   │   │               │   │   └── RoleController.java
│   │   │               │   ├── service/
│   │   │               │   │   └── RoleService.java
│   │   │               │   ├── repository/
│   │   │               │   │   └── RoleRepository.java
│   │   │               │   └── entity/
│   │   │               │       └── Role.java
│   │   │               │
│   │   │               ├── movie/
│   │   │               │   ├── controller/
│   │   │               │   │   └── MovieController.java
│   │   │               │   ├── service/
│   │   │               │   │   └── MovieService.java
│   │   │               │   ├── repository/
│   │   │               │   │   └── MovieRepository.java
│   │   │               │   ├── entity/
│   │   │               │   │   └── Movie.java
│   │   │               │   └── dto/
│   │   │               │       ├── MovieRequest.java
│   │   │               │       ├── MovieResponse.java
│   │   │               │       └── MovieUpdateRequest.java
│   │   │               │
│   │   │               ├── series/
│   │   │               │   ├── controller/
│   │   │               │   │   └── SeriesController.java
│   │   │               │   ├── service/
│   │   │               │   │   └── SeriesService.java
│   │   │               │   ├── repository/
│   │   │               │   │   └── SeriesRepository.java
│   │   │               │   ├── entity/
│   │   │               │   │   └── Series.java
│   │   │               │   └── dto/
│   │   │               │       ├── SeriesRequest.java
│   │   │               │       └── SeriesResponse.java
│   │   │               │
│   │   │               ├── episode/
│   │   │               │   ├── controller/
│   │   │               │   │   └── EpisodeController.java
│   │   │               │   ├── service/
│   │   │               │   │   └── EpisodeService.java
│   │   │               │   ├── repository/
│   │   │               │   │   └── EpisodeRepository.java
│   │   │               │   ├── entity/
│   │   │               │   │   └── Episode.java
│   │   │               │   └── dto/
│   │   │               │       ├── EpisodeRequest.java
│   │   │               │       └── EpisodeResponse.java
│   │   │               │
│   │   │               ├── genre/
│   │   │               │   ├── controller/
│   │   │               │   │   └── GenreController.java
│   │   │               │   ├── service/
│   │   │               │   │   └── GenreService.java
│   │   │               │   ├── repository/
│   │   │               │   │   └── GenreRepository.java
│   │   │               │   ├── entity/
│   │   │               │   │   └── Genre.java
│   │   │               │   └── dto/
│   │   │               │       ├── GenreRequest.java
│   │   │               │       └── GenreResponse.java
│   │   │               │
│   │   │               ├── favorite/
│   │   │               │   ├── controller/
│   │   │               │   │   └── FavoriteController.java
│   │   │               │   ├── service/
│   │   │               │   │   └── FavoriteService.java
│   │   │               │   ├── repository/
│   │   │               │   │   └── FavoriteRepository.java
│   │   │               │   └── entity/
│   │   │               │       └── Favorite.java
│   │   │               │
│   │   │               ├── watch_history/
│   │   │               │   ├── controller/
│   │   │               │   │   └── WatchHistoryController.java
│   │   │               │   ├── service/
│   │   │               │   │   └── WatchHistoryService.java
│   │   │               │   ├── repository/
│   │   │               │   │   └── WatchHistoryRepository.java
│   │   │               │   └── entity/
│   │   │               │       └── WatchHistory.java
│   │   │               │
│   │   │               ├── subscription/
│   │   │               │   ├── controller/
│   │   │               │   │   └── SubscriptionController.java
│   │   │               │   ├── service/
│   │   │               │   │   └── SubscriptionService.java
│   │   │               │   ├── repository/
│   │   │               │   │   └── SubscriptionRepository.java
│   │   │               │   ├── entity/
│   │   │               │   │   ├── SubscriptionPlan.java
│   │   │               │   └── ClientSubscription.java
│   │   │               │   └── dto/
│   │   │               │       ├── SubscriptionRequest.java
│   │   │               │       └── SubscriptionResponse.java
│   │   │               │
│   │   │               ├── email/
│   │   │               │   ├── service/
│   │   │               │   │   └── EmailService.java
│   │   │               │   ├── config/
│   │   │               │   │   └── EmailConfig.java
│   │   │               │   └── dto/
│   │   │               │       └── EmailRequest.java
│   │   │               │
│   │   │               └── storage/
│   │   │                   ├── service/
│   │   │                   │   └── StorageService.java
│   │   │                   ├── config/
│   │   │                   │   └── StorageConfig.java
│   │   │                   └── dto/
│   │   │                       └── FileUploadResponse.java
│   │   │
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-dev.yml
│   │       ├── application-prod.yml
│   │       ├── static/
│   │       └── templates/
│   │
│   └── test/
│       └── java/
│           └── com/
│               └── tufu/
│                   └── movie/
│                       ├── auth/
│                       ├── client/
│                       ├── movie/
│                       └── episode/
│
├── .mvn/
├── mvnw
├── mvnw.cmd
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── .env
├── .gitignore
└── README.md
