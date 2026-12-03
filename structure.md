# Project structure

Application code lives under `src/main/java/com/tufu/movie` and is organized by feature. Most features keep their controllers, services, repositories, entities, and DTOs together in subpackages.

| Package | Responsibility |
| --- | --- |
| `content` | Movie, series, season, episode, and genre management. Shared browse sorting and content validation live at the package root. |
| `catalog` | Home feed and cross-title search. |
| `viewer`, `favorite`, `watchhistory` | Viewer-specific access, favorites, and playback progress. |
| `playback`, `storage` | Playback responses, media uploads and serving, and HLS transcoding. |
| `client`, `users` | Client and admin accounts, each with its own authentication subpackage. |
| `authorization`, `security` | Roles, permissions, principal handling, and tokens. |
| `wallet`, `payment` | Coins, purchases, and payment processing. |
| `dashboard`, `email` | Admin dashboard endpoints and outbound email. |
| `common`, `exception`, `config` | Shared API types, exception handling, and Spring configuration. |

Runtime configuration is in `src/main/resources/application.yaml`. Tests live under `src/test/java/com/tufu/movie` and use the same feature package names as the application.
