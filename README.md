# Tufu-Movie-API

Spring Boot 4 · Java 21 · Maven · PostgreSQL. Serves the Flutter app, the
React web client and the admin dashboard.

Base URL: `http://localhost:8099/api/v1` (`server.servlet.context-path`).

## Build

Needs JDK 21 (`JAVA_HOME` must point at it, not Java 8 or 11).

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.12.101-hotspot"
.\mvnw.cmd clean test-compile
.\mvnw.cmd spring-boot:run
```

## Package layout

One package per feature; inside it the usual `controller / dto / entity /
mapper / repository / service` sub-packages, only the ones it needs.

```text
com.tufu.movie
├── TufuMovieApplication
│
├── config/          Spring Security, JWT, CORS, Resend, data seeder
├── security/        Principals (who is calling) and token/ (JWT + refresh tokens, shared by staff and clients)
├── exception/       GlobalExceptionHandler and the exceptions it maps to ProblemDetail
├── common/          PageResponse, ContentStatus, ViewerState, …
│
├── users/           staff accounts (admin dashboard)
│   └── auth/        staff sign-in          → /admin/auth/*
├── authorization/   roles and permissions  → /admin/roles, /admin/permissions
│
├── client/          viewer accounts
│   ├── auth/        viewer sign-in, email verification, social sign-in → /auth/*
│   └── clientsocialaccount/   Google / Facebook / Apple identities
│
├── content/         the catalogue that staff manage
│   ├── movie/  series/  season/  episode/  genre/
│   └── ContentRules
├── catalog/         read-only home and search feeds for apps → /catalog/*
├── viewer/          per-viewer state on titles (owned, in My List, resume point)
├── playback/        access check + signed stream URLs → /playback/*
├── favorite/        My List
├── watchhistory/    playback progress
├── wallet/          coins, coin packs, purchases → /wallet, /coin-packages, /purchases
├── payment/         coin top-ups and the provider webhook → /payments
├── storage/         uploads and media serving → /media/*
├── email/           outgoing mail
└── dashboard/       admin stats
```

Rules of thumb:

- Staff-only endpoints live under `/admin/**`; viewer endpoints don't.
- A feature's controller only calls its own service; services may call other
  features' services.
- Errors are thrown as exceptions from `exception/` (or a feature's own) and
  rendered as `ProblemDetail` with an optional `code`
  (`INSUFFICIENT_COINS`, `PURCHASE_REQUIRED`).
