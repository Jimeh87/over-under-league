# Upcoming Games Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Serve today's NBA games with each league member's stake from a new `/api/upcoming-games` endpoint and render them in the already-built Upcoming Games section.

**Architecture:** Same shape as standings: a Bell Media client call (`integration/bellmediaclient`) → a clientbridge adapter behind a core `NbaScheduleProvider` interface → `UpcomingGamesService` joins games with picks (`UserPicksService`) and lines (`OverUnderService`) and computes net values with a small calculator next to `PaceCalculator` → controller DTOs. Angular fetches with the viewer's local date and replaces the mock.

**Tech Stack:** Spring Boot 4.2 / Java 25 / Jackson 3 / RestTemplate / Caffeine; JUnit 5, AssertJ, Mockito, MockRestServiceServer, JSONAssert; Angular 22.

**Spec:** `docs/superpowers/specs/2026-12-19-upcoming-games-design.md`

## Global Constraints

- Schedule URL: `https://next-gen.sports.bellmedia.ca/v2/schedule/sports/basketball/leagues/nba?brand=tsn&lang=en&grouping=<date>&nbDaysOrWeeksToShow=1` (no auth). Response: JSON object keyed by date → array of events.
- Only regular-season games (`seasonTypeId == 1`); games no league member has a stake in are left out.
- Team matching by `seoIdentifier` == `Team.tsnSlug` (`Team.findByTsnSlug`); unknown slugs are skipped, never thrown.
- Sides: an Over pick cheers for its team; an Under pick cheers for the opponent.
- A pick on a team with line `L` (82-game season): Over moves `1 − L/82` on a team win and `−L/82` on a loss; Under moves the negatives.
- A member's value for a side = sum over all their picks in that game of the move if that side wins. Members appear under every side they have a pick cheering for (both sides → same net under both).
- `TSNP` call letters display as `TSN+`; other call letters as given; no stations → `null`.
- Schedule cached 5 minutes per date; standings cache stays 60 minutes.
- If the schedule can't be fetched, the section keeps its header and says "Couldn't load today's games."; the standings still load.
- Live games show only the period ("Q3", "Half", "End Q3", "OT", "2OT"), shortened server-side; no clock, no auto-refresh.
- Values stay unrounded (one decimal); no rounding label. Section name stays "Upcoming Games".
- The page sends the viewer's local date (`YYYY-MM-DD`); times are rendered in the viewer's time zone.
- Commit trailers: `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` and `Claude-Session: https://claude.ai/code/session_01Mx4qANgusY2WxExNyvegta`. Never commit `.impeccable/`.

## Review Focus

1. A postponed/cancelled/suspended game must not show the red live dot → `toState` test in Task 2 maps those statuses to `SCHEDULED` with their status text.
2. A member with picks on both teams of one game shows the same net (can be negative) under both teams → Task 3 test `memberOnBothSidesGetsSameNetUnderBoth`.
3. Bell Media down or returning garbage must not break the page → Task 4 test `scheduleFailureIs503`; Task 5 shows the error row while standings load.
4. A date the feed has no entry for (off-day, All-Star break) → Task 2 test `missingDateKeyMeansNoGames`; UI shows "No games with league picks today."
5. A malformed `date` query parameter → Task 4 test `badDateIs400`.

Live-game mapping (`statusId` other than 1/4) is inferred, not observed: no game was live while writing this. After shipping, check one live game against the feed and adjust `toState` if needed.

---

### Task 1: Result value calculator

**Files:**
- Create: `src/main/java/com/overunderleague/core/overunderpace/ResultValueCalculator.java`
- Test: `src/test/java/com/overunderleague/core/overunderpace/ResultValueCalculatorTest.java`

**Interfaces:**
- Produces: `static double ResultValueCalculator.move(BigDecimal line, WagerType wager, boolean teamWins)` — uses `PaceCalculator.TOTAL_GAMES` (82); unrounded.

- [ ] **Step 1: Write the failing tests**

```java
@Test void overGainsOneMinusLinePaceOnWin()   { assertThat(move(new BigDecimal("41"), OVER, true)).isCloseTo(0.5, within(1e-9)); }
@Test void overLosesLinePaceOnLoss()          { assertThat(move(new BigDecimal("41"), OVER, false)).isCloseTo(-0.5, within(1e-9)); }
@Test void underGainsLinePaceOnLoss()         { assertThat(move(new BigDecimal("62.5"), UNDER, false)).isCloseTo(62.5 / 82, within(1e-9)); }
@Test void underLosesOnWin()                  { assertThat(move(new BigDecimal("62.5"), UNDER, true)).isCloseTo(-(1 - 62.5 / 82), within(1e-9)); }
```

- [ ] **Step 2: Run** `./mvnw test -Dtest=ResultValueCalculatorTest` — Expected: compilation failure (class missing).
- [ ] **Step 3: Implement `move`** (Over: `teamWins ? 1 − L/82 : −L/82`; Under: negate).
- [ ] **Step 4: Run** the same command — Expected: 4 tests pass.
- [ ] **Step 5: Commit** `Add result value calculator for a single game`.

### Task 2: Schedule from Bell Media

**Files:**
- Create: `core/schedule/NbaScheduleProvider.java`, `core/schedule/NbaGame.java`, `core/schedule/GameState.java`
- Create: `integration/bellmediaclient/api/ScheduleEvent.java`, `ScheduleEventDetail.java`, `ScheduleCompetitor.java`, `BroadcastStation.java` (records, `@JsonIgnoreProperties(ignoreUnknown = true)`)
- Modify: `integration/bellmediaclient/BellMediaClient.java`, `configuration/CacheConfiguration.java`, `src/main/resources/application.properties`
- Create: `integration/clientbridge/bellmediaclient/BellMediaClientNbaScheduleProvider.java`
- Test: `src/test/java/.../integration/clientbridge/bellmediaclient/BellMediaClientNbaScheduleProviderTest.java`; fixtures `src/test/resources/bellmedia/nba-schedule-2026-12-18.json`, `nba-schedule-2026-12-19.json`

**Interfaces:**
- Produces:
  - `enum GameState { SCHEDULED, LIVE, FINAL }`
  - `record NbaGame(Instant startTime, GameState state, String statusText, String broadcast, Team away, Team home, boolean awayWon, boolean homeWon)` — `statusText` null when `SCHEDULED` unless the game is postponed/cancelled/suspended.
  - `interface NbaScheduleProvider { List<NbaGame> getGames(LocalDate date); }` — ordered by `startTime`.
  - `BellMediaClient.findSchedule(LocalDate date): Map<String, List<ScheduleEvent>>`, `@Cacheable("bellMediaSchedule")`, URL from `app.bellmediaclient.scheduleUrl` with a `{date}` URI variable.
  - API records: `ScheduleEvent(Integer seasonTypeId, ScheduleEventDetail event)`; `ScheduleEventDetail(String dateGMT, String status, Integer statusId, List<BroadcastStation> broadcastStations, ScheduleCompetitor top, ScheduleCompetitor bottom)`; `ScheduleCompetitor(String seoIdentifier, Boolean hasWon)`; `BroadcastStation(String callLetters)`. `top` is away, `bottom` is home. `dateGMT` has no zone (`2026-12-19T23:00:00`) and is UTC.

- [ ] **Step 1: Save fixtures** (past days are stable):
  `curl -s '<schedule URL with grouping=2026-12-18>' > src/test/resources/bellmedia/nba-schedule-2026-12-18.json` and the same for `2026-12-19`.
- [ ] **Step 2: Write the failing tests** (pattern: `BellMediaClientNbaStandingsProviderTest`, `MockRestServiceServer` on a plain `RestTemplate`):

```java
@Test void mapsScheduledGames()          // 2026-12-19: 4 games; first = TRAIL_BLAZERS @ HORNETS, startTime 2026-12-19T23:00:00Z, SCHEDULED, statusText null, broadcast null
@Test void mapsTsnPlusBroadcast()        // 2026-12-19: BULLS @ MAVERICKS broadcast "TSN+"
@Test void mapsFinalsWithWinner()        // 2026-12-18: 12 games all FINAL, statusText "Final"; THUNDER @ HORNETS homeWon true, awayWon false
@Test void ordersByStartTime()
@Test void missingDateKeyMeansNoGames()  // response "{}" → empty list
@Test void skipsNonRegularSeasonAndUnknownTeams() // inline JSON: one seasonTypeId 2 event, one with seoIdentifier "nope" → empty list
@Test void toStateMapsStatuses()         // static toState(statusId, status): (1,"Pre-Game")→SCHEDULED; (4,"Final")→FINAL; (4,"Final/OT")→FINAL;
                                         // (2,"3rd Qtr 4:12")→LIVE; (5,"Postponed")→SCHEDULED; (9,"Cancelled")→SCHEDULED; (3,"Suspended")→SCHEDULED
@Test void shortPeriodForLiveGames()     // static shortPeriod(status): "3rd Qtr 4:12"→"Q3"; "1st Quarter"→"Q1"; "Halftime"→"Half"; "End of 3rd Quarter"→"End Q3";
                                         // "OT 1:02"→"OT"; "2nd OT"→"2OT"; unrecognised "Delayed"→"Live"
```

- [ ] **Step 3: Run** `./mvnw test -Dtest=BellMediaClientNbaScheduleProviderTest` — Expected: compilation failure.
- [ ] **Step 4: Implement.** Property `app.bellmediaclient.scheduleUrl=https://next-gen.sports.bellmedia.ca/v2/schedule/sports/basketball/leagues/nba?brand=tsn&lang=en&nbDaysOrWeeksToShow=1&grouping={date}`. `findSchedule` uses `restTemplate.exchange(url, GET, null, new ParameterizedTypeReference<Map<String, List<ScheduleEvent>>>() {}, date.toString())`. Provider reads `map.getOrDefault(date.toString(), List.of())`. `toState`: statusId 1 → SCHEDULED; statusId 4 or status starting with "Final" → FINAL; status containing "postpon", "cancel" or "suspend" (case-insensitive) → SCHEDULED; otherwise LIVE. `statusText` = feed `status` for LIVE, FINAL and postponed-type SCHEDULED, else null. Register `"bellMediaSchedule"` via `cacheManager.registerCustomCache(..., Caffeine.newBuilder().expireAfterWrite(5, MINUTES).build())`.
- [ ] **Step 5: Run** the same command — Expected: 8 tests pass. LIVE `statusText` is `shortPeriod(status)`.
- [ ] **Step 6: Commit** `Read the NBA schedule from Bell Media`.

### Task 3: Upcoming games service

**Files:**
- Create: `core/upcominggames/UpcomingGamesService.java`
- Create: `controller/api/UpcomingGamesDto.java`, `UpcomingGameDto.java`, `GameSideDto.java`, `BackerDto.java`, `GamePickDto.java` (records)
- Test: `src/test/java/com/overunderleague/core/upcominggames/UpcomingGamesServiceTest.java`

**Interfaces:**
- Consumes: `ResultValueCalculator.move` (Task 1); `NbaScheduleProvider`, `NbaGame`, `GameState` (Task 2); `UserPicksService.list()`, `OverUnderService.get(Team).getWinOverUnder()`.
- Produces: `UpcomingGamesDto UpcomingGamesService.list(LocalDate date)`, with
  `UpcomingGamesDto(LocalDate date, List<UpcomingGameDto> games)`;
  `UpcomingGameDto(Instant startTime, GameState state, String statusText, String broadcast, GameSideDto away, GameSideDto home)`;
  `GameSideDto(String teamNickname, boolean won, List<BackerDto> backers)`;
  `BackerDto(String userNickname, double value, List<GamePickDto> picks)`;
  `GamePickDto(String teamNickname, WagerType wager, BigDecimal winOverUnder)`.
  JSON field names must match `src/main/angular/app/service/upcoming-games.interface.ts` exactly (`date` as `"2026-12-19"`, `startTime` ISO instant, `state`, `statusText`, `broadcast`, `away`/`home`, `teamNickname`, `won`, `backers`, `userNickname`, `value`, `picks`, `wager`, `winOverUnder`).

- [ ] **Step 1: Write the failing tests** (Mockito mocks for the three collaborators; lines and picks given inline):

```java
@Test void overPickCheersOwnTeam()            // Jim HAWKS OVER, line 43.5; MAGIC @ HAWKS → home.backers = [Jim, value 0.47, picks [Hawks OVER 43.5]]; away.backers empty
@Test void underPickCheersOpponent()          // Stu TRAIL_BLAZERS UNDER 40.5; TRAIL_BLAZERS @ HORNETS → home.backers = [Stu, 0.49]
@Test void memberOnBothSidesGetsSameNetUnderBoth() // Jim MAGIC OVER 47.5 + HAWKS OVER 43.5 → Jim under both sides, value -0.11 each, picks [Magic OVER, Hawks OVER] on both
@Test void gamesWithoutStakesAreLeftOut()     // KNICKS @ NETS, nobody picked either → games empty
@Test void valuesRoundedToTwoDecimals()       // 0.4695... → 0.47
@Test void sideCarriesWinnerFromFinal()       // FINAL game with homeWon → home.won true, away.won false
@Test void backersOrderedByValueThenName()
@Test void gamesOrderedLiveThenScheduledThenFinal() // within each state by startTime
```

- [ ] **Step 2: Run** `./mvnw test -Dtest=UpcomingGamesServiceTest` — Expected: compilation failure.
- [ ] **Step 3: Implement `list(LocalDate)`.** For each game: for each side, a member backs it if any of their picks on `away`/`home` cheers that side; their value = Σ `move(line, wager, pick.team == side's team)` over all their picks on either team, rounded HALF_UP to 2 dp; `picks` lists all their picks in the game. Keep games where either side has backers. Team nicknames from `Team.getNickname()`.
- [ ] **Step 4: Run** the same command — Expected: 8 tests pass.
- [ ] **Step 5: Commit** `Compute each member's stake in today's games`.

### Task 4: Endpoint and contract

**Files:**
- Create: `controller/UpcomingGamesController.java`
- Modify: `src/test/java/com/overunderleague/controller/ApiContractTest.java`
- Create: `src/test/java/com/overunderleague/controller/StubSchedule.java`; fixture `src/test/resources/api-contract/upcoming-games.json` (recorded)
- Modify: `CLAUDE.md` (endpoint list, ApiContractTest paragraph)

**Interfaces:**
- Consumes: `UpcomingGamesService.list(LocalDate)` (Task 3), `NbaScheduleProvider` (Task 2).
- Produces: `GET /api/upcoming-games?date=YYYY-MM-DD` → `UpcomingGamesDto` JSON; missing `date` → today in `America/Toronto`; unparseable → 400; schedule fetch failure (`RestClientException`) → 503.

- [ ] **Step 1: Write the failing tests** in `ApiContractTest` with `@MockitoBean NbaScheduleProvider`; `StubSchedule.forDate(LocalDate.of(2026, 12, 19))` returns four games covering SCHEDULED, SCHEDULED with "TSN+", LIVE ("Q3 4:12"), FINAL with a winner, using real 2026 picks so at least one game has backers on both sides and one has none (LIVE statusText "Q3"):

```java
@Test void upcomingGamesMatchContract()   // GET /api/upcoming-games?date=2026-12-19 → STRICT match upcoming-games.json (pretty-print objects as well as arrays)
@Test void badDateIs400()                 // ?date=19-12-2026 → 400
@Test void scheduleFailureIs503()         // provider throws ResourceAccessException → 503
```

- [ ] **Step 2: Run** `./mvnw test -Dtest=ApiContractTest` — Expected: the three new tests fail (404).
- [ ] **Step 3: Implement the controller** (`@RequestParam(required = false) LocalDate date`, `@DateTimeFormat(iso = DATE)`; catch `RestClientException` → `ResponseStatusException(SERVICE_UNAVAILABLE)`).
- [ ] **Step 4: Record** `./mvnw test -Dtest=ApiContractTest#upcomingGamesMatchContract -DrecordContract=true` (fails by design, writes the fixture); read the fixture and check it against the spec's sides/values rules by hand; then run `./mvnw test -Dtest=ApiContractTest` — Expected: all pass.
- [ ] **Step 5: Update CLAUDE.md**, then **commit** `Serve /api/upcoming-games`.

### Task 5: Wire the Angular section to the API

**Files:**
- Create: `src/main/angular/app/service/upcoming-games.service.ts`
- Modify: `src/main/angular/app/app.component.ts`, `app.component.html`, `upcoming-games/upcoming-games.component.{ts,html}`
- Delete: `src/main/angular/app/upcoming-games/upcoming-games.mock.ts`
- Commit with the already-built (uncommitted) `upcoming-games/*` component and `service/upcoming-games.interface.ts`

**Interfaces:**
- Consumes: `GET /api/upcoming-games?date=` (Task 4).
- Produces: `UpcomingGamesService.getUpcomingGames(date: string): Observable<UpcomingGames>`; `UpcomingGamesComponent` input `state: { status: 'loading' } | { status: 'error' } | { status: 'loaded', upcomingGames: UpcomingGames }` (replaces the `upcomingGames` input).

- [ ] **Step 1:** Service mirrors `UserStandingsService`; `date` is the viewer's local date `YYYY-MM-DD` from `getFullYear/getMonth/getDate` (never `toISOString`, which is UTC).
- [ ] **Step 2:** `AppComponent` requests upcoming games in parallel with standings (neither waits for the other); the section renders once standings are loaded, showing the header plus a `text-sm text-gray-500` row "Loading today's games…" / "Couldn't load today's games." / "No games with league picks today." for loading / error / empty. On `visibilitychange` to visible, if the local date differs from the one fetched, refetch. Remove the mock.
- [ ] **Step 3: Verify** `npm run build` — Expected: exit 0, no NG warnings.
- [ ] **Step 4: Verify in a browser** against the real backend (`./mvnw clean package -DskipTests`, jar on a free port, ng serve proxied to it): today's real games with stakes; one value matches a hand calculation; a dead `app.bellmediaclient.scheduleUrl` shows the error row while standings load; no console errors at 1280/390/360px.
- [ ] **Step 5: Commit** `Show Upcoming Games from the live schedule`.

### Task 6: UI review fixes

**Files:**
- Modify: `upcoming-games/upcoming-games.component.{html,ts}`, `src/main/angular/styles.css`
- Create: `public/assets/check.svg` (authored: a light single-stroke check, `stroke="currentColor"`, `viewBox="0 0 16 16"`, 1rem, matching the chevrons' weight; a placeholder: Jim will swap in the Font Awesome Pro check later, same file name)

Apply, in one pass (spec "UI review follow-ups"):
- `<h2>` for the title (same classes) with a right-aligned `Pts if they win` label in the header row; sr-only `points if {team} win` after each value.
- Each side's names: `role="list"` + `aria-label="If {team} win"`, entries `role="listitem"` (needed because `sm:contents` drops list semantics).
- Final: check icon (`<app-svg name="check">`, `text-gray-500`, `aria-hidden`) after the winning team plus sr-only "won"/"lost"; losing side text `text-gray-500`; no `text-gray-400` anywhere in the section; broadcast label `text-gray-500`.
- `.negative-number` → `color: var(--color-red-700)` in `styles.css`.
- Live: dot stays `bg-red-600`; text `text-gray-900 font-medium`.
- Pick line `{team} {Over|Under} {winOverUnder}`; pick lines may wrap below `sm` (drop `whitespace-nowrap` there).
- Colour class from the rounded value; `0.0` → neutral, no sign.
- Team names `font-semibold text-gray-900`.
- Status cell fixed width on phones so the team column's left edge matches the standings' name column (measure both in the browser).
- `nameColumns(game) > 3` → that game uses the stacked layout at every width.

- [ ] **Step 1:** Make the changes; `npm run build` exit 0.
- [ ] **Step 2: Verify** with screenshots at 1280/390/360/320 using a page with injected stress data (4 backers per side, long names, Final with winner, LIVE "End Q3", value 0.04): no horizontal overflow, no element past the page border; `impeccable detect --json http://localhost:<port>/ --viewport 1280x900` and `390x844` report no low-contrast findings inside `app-upcoming-games`.
- [ ] **Step 3: Commit** `Upcoming Games: accessibility, contrast and layout fixes from UI review`.

### Task 7: "This is me" highlight

**Files:**
- Create: `src/main/angular/app/service/me.service.ts`
- Modify: `upcoming-games/upcoming-games.component.{html,ts}`

**Interfaces:**
- Produces: `MeService.me: Signal<string | null>`, `MeService.toggle(userNickname: string): void` (localStorage key `overUnderLeague.me`; toggling the current name clears it).

- [ ] **Step 1:** Each member name in Upcoming Games is a `<button type="button">` (styled as text, visible focus ring) that calls `toggle`; `aria-pressed` reflects whether it is "me". The chosen member's entries get `bg-gray-50 rounded` and `text-gray-900`.
- [ ] **Step 2: Verify** in the browser: tapping a name highlights all that member's entries across games, survives reload, tapping again clears; keyboard Tab + Enter works.
- [ ] **Step 3: Commit** `Upcoming Games: tap your name to highlight your entries`.

### Task 8: Full verification

- [ ] `./mvnw clean verify` — Expected: BUILD SUCCESS, all tests pass (35 existing + new).
- [ ] Run the packaged jar; `walkthrough.js` still reports 8 players / 32 picks and no console errors; screenshot the section on desktop and mobile.
- [ ] Re-run `/impeccable critique` on the section; compare with the first run (23/40).
