# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What This Is

An NBA Over/Under League tracker — a full-stack Spring Boot + Angular app that fetches live NBA standings (from the Bell Media JSON feed behind TSN's standings page, with older REST clients and Selenium scrapers kept in the source as fallbacks), compares them against CSV-defined over/under limits, and scores user picks. Deployed to DigitalOcean App Platform automatically by CircleCI on every push to `master`.

## Commands

Requires JDK 25 (Spring Boot 4.2; Lombok is wired as an annotation processor in `pom.xml`).

### Backend (Maven)
```bash
./mvnw clean install          # Full build (compiles Java + builds Angular, runs tests)
./mvnw clean install -DskipTests  # Build without tests
./mvnw spring-boot:run        # Run backend on :8080
./mvnw test                   # Run all Java tests
./mvnw test -Dtest=PaceCalculatorTest                          # Run single test class
./mvnw test -Dtest=PaceCalculatorTest#testCalculate_...        # Run single test method
./mvnw verify                 # Run unit + integration tests (Surefire + Failsafe)
```

`ApiContractTest` pins the JSON of `/api/user-scores`, `/api/over-under-teams`, `/api/upcoming-games` (against a stub day of games, `StubSchedule`), the player-selections report, SPA fallback and actuator endpoints against fixtures in `src/test/resources/api-contract` (JSON is compared by structure and value, so number formatting such as `1.0` vs `1` is not pinned). Re-record deliberately with `./mvnw test -Dtest=ApiContractTest -DrecordContract=true`.

### Frontend (Angular)
```bash
npm start       # Dev server on :4200, proxied to backend at :8080
npm run build   # Production build (output: dist/overunderleague/browser)
npm test        # Karma + Jasmine tests (Chrome)
npm run watch   # Watch mode build
```

### Docker (local)
```bash
./mvnw clean install && docker run -p 8080:8080 --rm -it $(docker build -q .)
```

## Architecture

**Data flow:** Angular → `GET /api/user-scores` → `UserScoreController` → `UserStandingsService` combines NBA standings + CSV over/under limits + pace calculation → JSON response rendered in standings table. Below it, the Upcoming Games section calls `GET /api/upcoming-games?date=<viewer's local date>` → `UpcomingGamesController` → `UpcomingGamesService` joins the Bell Media schedule (`NbaScheduleProvider`) with picks, lines and standings (each team's record and pace) and computes what each result is worth per member (`ResultValueCalculator`).

### Backend packages (`src/main/java/com/overunderleague/`)
- `core/overunder` — loads per-team over/under values from `over-under-2026.csv` (one CSV per season; the constant in `OverUnderService` picks it)
- `core/standing` — NBA standings model
- `core/overunderpace` — pace calculation (how far ahead/behind each team is vs their limit)
- `core/userscore` — user picks from `user-picks-2026.csv` (constant in `UserPicksService`) and scoring logic. A pick's points are wins ahead of (Over) or behind (Under) its line's pace so far, `wins − line × gamesPlayed / 82`, kept unrounded: each pick and each total is shown to one decimal (also at season end, when picks land on a half, e.g. +6.5) and the table is ordered by the unrounded totals. Each member's panel also shows a grey "Projected final": per pick, wins so far plus the remaining games at the record blended with the line (the line counts as 30 games, `PaceCalculator.LINE_WEIGHT_IN_GAMES`), minus the line
- `integration/bellmediaclient` — **active standings and schedule source**: REST client for `next-gen.sports.bellmedia.ca` (the feed TSN's standings widget uses); no browser needed. Schedule cached 5 minutes per date (`bellMediaSchedule`), standings 60.
- `integration/nbaclient`, `nbaclient2` — older REST clients for NBA official data (unused)
- `integration/nbascraper`, `integration/tsnscraper` (+ their `clientbridge` packages, `util/WebDriverFactory`) — Selenium scrapers, **currently excluded from the build**: their dependencies are commented out in `pom.xml` and `maven-compiler-plugin` excludes them (and their tests). Re-enable by following the comment above the commented-out deps in `pom.xml` (deps + `selenium.version`, compiler excludes, scraper lines in `application.properties`, the `tsnStandings` cache, Chromium in the `Dockerfile`). They start Chrome and are memory-heavy.
- `core/schedule` — NBA schedule model (`NbaGame`, `GameState`, `NbaScheduleProvider`)
- `core/upcominggames` — today's games with each member's stake
- `controller` — REST endpoints (`/api/user-scores`, `/api/over-under-teams`, `/api/upcoming-games`, `/api/reports/player-selections`)
- `integration/clientbridge/*` — one adapter + `NbaStandingsProvider` per source, mapping it to `NbaTeamStanding`
- `configuration` — Spring config including `NbaStandingsProviderConfiguration` (selects which data source to use)

### Frontend (`src/main/angular/`)
Angular 22 app (standalone components, `@if`/`@for` control flow, Tailwind 4 via `.postcssrc.json`; global styles in `styles.css`) bootstrapped via `main.ts`. Main component is `app/standings` which calls `UserStandingsService`. The `hot-cold-icon` component renders visual over/under pace indicators.

### Key config
- `src/main/resources/application.properties` — standings and schedule URLs (`app.bellmediaclient.standingsUrl`, `app.bellmediaclient.scheduleUrl` etc.), scraper headless mode (`app.tsnscraper.headless`, commented out while scrapers are disabled)
- `proxy.conf.json` — dev proxy routes `/api/**` to `localhost:8080`

### Build integration
`frontend-maven-plugin` in `pom.xml` downloads Node v24.24.0 and runs `npm install` + `npm run build` as part of `./mvnw clean install`. Angular output lands in `target/classes/static/`, served by Spring Boot.

### Docker
The `Dockerfile` uses Alpine JRE 25. The Chromium + ChromeDriver install (and `CHROME_SINGLE_PROCESS=true`, needed under DigitalOcean's gVisor) is commented out while the Selenium scrapers are disabled.

## Deployment

Push to `master` → CircleCI builds + tests → pushes the Docker image to Docker Hub (tagged `latest` and the commit SHA) → `scripts/deploy-app-platform.sh` starts a DigitalOcean App Platform deployment and waits for it to go live (the job fails if it doesn't). Needs `DIGITALOCEAN_ACCESS_TOKEN` and `DO_APP_ID` set in the CircleCI project's environment variables. A manual redeploy from the DigitalOcean dashboard still works.
