# Full Project Upgrade Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Move the project to Java 25, Spring Boot 4.2, Angular 22, Node 24 and Tailwind 4 with no visible or API behavior change.

**Architecture:** Pin today's behavior first (an API contract test plus a screenshot of the standings page), then upgrade in layers — JVM/build, Spring Boot, Angular, Tailwind — re-running the contract test and comparing screenshots after each. One commit per task on branch `upgrade-dependencies`.

**Tech Stack:** Maven wrapper, Spring Boot, Lombok, Selenium/WebDriverManager, Caffeine, Angular CLI (`ng update`), Tailwind, Docker (Alpine + Chromium), CircleCI.

**Spec:** `docs/superpowers/specs/2026-12-18-full-upgrade-design.md`

## Global Constraints

- Java 25 everywhere: `java.version` in `pom.xml`, `eclipse-temurin:25-jre-alpine` in `Dockerfile`, `cimg/openjdk:25.0` in `.circleci/config.yml`, `java.runtime.version=25` in `system.properties`.
- Spring Boot `4.2.1` at the end (Task 2 stops at `3.5.16` as the stepping stone).
- Node `v24.24.0` in the Maven build; `frontend-maven-plugin` `2.0.2`; `nodeDownloadRoot` `https://nodejs.org/dist/`.
- Angular `22.x` (latest), stepped 18 → 19 → 20 → 21 → 22 with `ng update`, one major per run.
- Tailwind `4.3.x`.
- Maven `3.9.16` via wrapper `3.3.4`.
- Prefer versions managed by the Spring Boot parent; only pin what Boot doesn't manage (WebDriverManager `6.4.1`) or where we want newer (Selenium `4.55.0` via the `selenium.version` property).
- No feature, scoring or data-source changes. No refactors beyond what an upgrade forces.
- Nothing merges to `master` in this plan; work stays on `upgrade-dependencies`.
- The default local JDK is 25 (mise). Task 1 runs on JDK 21: `export JAVA_HOME=~/.local/share/mise/installs/java/temurin-21.0.12+101.0.LTS`. From Task 2 on, use the default JDK 25.
- Baseline artifacts live in `/private/tmp/claude-501/-Users-jimrennie-dev-over-under-league/b40a3b74-2075-4f93-a76a-c4688acbb2b3/scratchpad/upgrade-baseline/` (call it `$BASELINE`).

## Review Focus

1. **JSON from `/api/user-scores`, `/api/over-under-teams` changes under Jackson 3** (Boot 4) — field names, number formatting of `BigDecimal`, enum values, nulls. The Angular page reads these by name; any drift breaks it silently. → contract test, Task 1. (The test compares JSON by structure and value — numbers by value — so a change in number *formatting* alone, e.g. `1.0` → `1`, is not caught; the Angular page parses numbers, so that is harmless.)
2. **Deep links / unknown paths stop falling back to `index.html`** (custom `PathResourceResolver` in `MvcConfiguration`) after Spring Framework 7. → contract test case, Task 1.
3. **`/actuator/health` and `/actuator/info` stop answering** — DigitalOcean health checks depend on them. → contract test case, Task 1.
4. **Live standings stop loading inside the Docker image** — the app now reads the Bell Media JSON feed (`BellMediaClient`, via `RestTemplate`), so Boot 4 / Jackson 3 must still deserialize it and HTTPS must work from the Alpine JRE. `BellMediaClientNbaStandingsProviderTest` covers deserialization against a saved response; the live call in the image is covered by the Docker smoke test, Task 6. (The TSN Chrome scraper stays in the code as an unused fallback; it only needs to keep compiling.)
5. **Tailwind 4 changes how the page looks** (default border colour, renamed `shadow`/`rounded`/`blur` utilities, font stack). → screenshot comparison, Tasks 4 and 5.

---

### Task 1: Pin current behavior (contract test + baseline screenshot)

Run this whole task on **JDK 21** against the code as it is now on the branch (no version changes yet).

**Files:**
- Create: `src/test/java/com/overunderleague/controller/ApiContractTest.java`
- Create: `src/test/java/com/overunderleague/controller/StubStandings.java`
- Create: `src/test/resources/api-contract/user-scores.json`
- Create: `src/test/resources/api-contract/over-under-teams.json`
- Create: `src/test/resources/api-contract/player-selections.txt`

**Interfaces:**
- Produces: `ApiContractTest` — every later task's verification runs it with `./mvnw test -Dtest=ApiContractTest`.
- Produces: `StubStandings.thirtyTeams(): List<NbaTeamStanding>` — deterministic standings for all 30 `Team` values. Wins/losses/last-ten derived from `Team.ordinal()` (e.g. wins = 5 + ordinal % 20, losses = 25 - ordinal % 20 minus a few, lastTen = ordinal % 11) so every team differs and some are over/under pace.

- [ ] **Step 1: Write `StubStandings` and `ApiContractTest`**

`ApiContractTest`: `@SpringBootTest` + `@AutoConfigureMockMvc`; replace the provider with `@MockitoBean NbaStandingsProvider` stubbed to return `StubStandings.thirtyTeams()`. Tests:

```java
@Test void userScoresMatchContract()        // GET /api/user-scores → 200, JSONAssert.assertEquals(fixture("user-scores.json"), body, JSONCompareMode.STRICT)
@Test void overUnderTeamsMatchContract()    // GET /api/over-under-teams → 200, STRICT against over-under-teams.json
@Test void playerSelectionsMatchContract()  // GET /api/reports/player-selections → 200, content type text/plain, body equals player-selections.txt exactly
@Test void unknownPathFallsBackToIndex()    // GET /standings/some/deep/link → 200, body contains "<app-root"
@Test void healthIsUp()                     // GET /actuator/health → 200, jsonPath("$.status") == "UP"
@Test void infoHasBuildVersion()            // GET /actuator/info → 200, jsonPath("$.build.version") == "2.1.0"
```

Fixture loading: read from classpath `api-contract/<name>`. If the system property `recordContract=true` is set, write the actual body to `src/test/resources/api-contract/<name>` and then fail with "recorded <name>" — that's the only way fixtures get created. STRICT mode tolerates property order (Jackson 3 sorts properties alphabetically) but not renamed/missing/extra fields or changed values or array order.

- [ ] **Step 2: Record fixtures on the current code**

Run: `./mvnw clean install -DskipTests && ./mvnw test -Dtest=ApiContractTest -DrecordContract=true`
Expected: the three contract tests fail with "recorded …"; the three files exist under `src/test/resources/api-contract/`. Open them: `user-scores.json` has 8 users with 4 picks each, `over-under-teams.json` has 30 teams.

- [ ] **Step 3: Run the contract test for real**

Run: `./mvnw test -Dtest=ApiContractTest`
Expected: `Tests run: 6, Failures: 0, Errors: 0`.

- [ ] **Step 4: Capture the baseline screenshot**

Start the app (`./mvnw spring-boot:run`, background), wait for `curl -sf localhost:8080/actuator/health`, warm the scraper cache with `curl -s localhost:8080/api/user-scores > $BASELINE/user-scores-live.json` (takes up to a minute), then:

```bash
"/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" --headless=new --hide-scrollbars \
  --window-size=1280,2200 --virtual-time-budget=15000 \
  --screenshot=$BASELINE/standings-before.png http://localhost:8080/
```

Do the same at `--window-size=390,2200` → `$BASELINE/standings-before-mobile.png`. Expected: both PNGs show the rendered standings table (not the loading spinner). Stop the app.

- [ ] **Step 5: Commit**

```bash
git add -- src/test/java/com/overunderleague/controller src/test/resources/api-contract
git commit -m "Add API contract test pinning current JSON and routing"
```

---

### Task 2: Java 25, Boot 3.5.16, build plugins, Docker and CI images

**Files:**
- Modify: `pom.xml`, `.mvn/wrapper/maven-wrapper.properties` (+ `mvnw`, `mvnw.cmd` regenerated), `Dockerfile`, `.circleci/config.yml`, `system.properties`

**Interfaces:**
- Consumes: `ApiContractTest` (Task 1).

- [ ] **Step 1: Confirm the build is broken on JDK 25 today**

Run (default JDK 25): `./mvnw -q compile`
Expected: FAIL, `cannot find symbol … variable log` (Lombok 1.18.34).

- [ ] **Step 2: Update `pom.xml`**

- Parent `spring-boot-starter-parent` → `3.5.16`; `java.version` → `25`.
- Lombok → `1.18.48`.
- Remove explicit `<version>` from `maven-clean-plugin`, `maven-resources-plugin`, `maven-surefire-plugin`, `maven-failsafe-plugin` (Boot manages them).
- Remove the `<source>21</source><target>21</target>` configuration from `maven-compiler-plugin` (Boot's parent sets `maven.compiler.release` from `java.version`). If the plugin block is then empty, delete it.

- [ ] **Step 3: Update the wrapper**

Run: `./mvnw wrapper:wrapper -Dmaven=3.9.16 -Dtype=only-script`
Expected: `maven-wrapper.properties` has `wrapperVersion=3.3.4` and `apache-maven-3.9.16`.

- [ ] **Step 4: Update runtime images**

`Dockerfile` base → `eclipse-temurin:25-jre-alpine`; `.circleci/config.yml` executor image → `cimg/openjdk:25.0` (confirm the tag exists: `curl -sf https://hub.docker.com/v2/repositories/cimg/openjdk/tags/25.0`); `system.properties` → `java.runtime.version=25`.

- [ ] **Step 5: Verify**

Run: `./mvnw clean verify`
Expected: `BUILD SUCCESS`; `ApiContractTest` 6/6 pass; no other test regresses (33 run, 8 skipped before this task, plus the 6 new).

- [ ] **Step 6: Commit**

```bash
git add -- pom.xml .mvn mvnw mvnw.cmd Dockerfile .circleci/config.yml system.properties
git commit -m "Upgrade to Java 25, Spring Boot 3.5, Lombok 1.18.48 and current Maven"
```

---

### Task 3: Spring Boot 4.2.1 and backend dependencies

**Files:**
- Modify: `pom.xml`, `src/test/java/com/overunderleague/controller/ApiContractTest.java`, any main class the compiler or migrator flags
- Modify (end of task): remove `spring-boot-properties-migrator`

**Interfaces:**
- Consumes: `ApiContractTest` (Task 1).

- [ ] **Step 1: Update `pom.xml`**

- Parent → `4.2.1`.
- `spring-boot-starter-web` → `spring-boot-starter-webmvc`.
- Add test dependency `spring-boot-starter-webmvc-test` (MockMvc auto-config moved there).
- `caffeine`: remove the explicit `2.7.0` version (Boot manages 3.x).
- Lombok: remove the explicit version (Boot manages 1.18.48).
- Add property `<selenium.version>4.55.0</selenium.version>`; remove the `selenium-java` explicit version; delete the `selenium-devtools-v138` dependency (nothing imports it).
- `webdrivermanager` → `6.4.1`.

- [ ] **Step 2: Fix compile errors**

Run: `./mvnw clean test-compile`
Expected first time: FAIL on `AutoConfigureMockMvc` import. Change it to `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`. Fix anything else the compiler reports with the minimal change (WebDriverManager 6 API, Caffeine 3, removed deprecated Spring APIs). `RestTemplate` stays — deprecation warnings are acceptable.

- [ ] **Step 3: Run the contract test**

Run: `./mvnw test -Dtest=ApiContractTest`
Expected: 6/6 pass. If a JSON fixture mismatches, the fix goes in the app (Jackson config or DTO), not the fixture — the Angular page depends on the current shape.

- [ ] **Step 4: Check migrator output and remove it**

Run: `./mvnw spring-boot:run` (background), wait for health, grep the startup log for `spring-boot-properties-migrator` / `has been renamed` / `is no longer supported`. Apply any renames it reports to `application.properties`. Then delete the `spring-boot-properties-migrator` dependency and stop the app.

- [ ] **Step 5: Verify**

Run: `./mvnw clean verify`
Expected: `BUILD SUCCESS`, `ApiContractTest` 6/6, no regressions.

- [ ] **Step 6: Commit**

```bash
git add -- pom.xml src/main src/test
git commit -m "Upgrade to Spring Boot 4.2, Selenium 4.55, WebDriverManager 6"
```

---

### Task 4: Node 24 and Angular 18 → 22

**Files:**
- Modify: `pom.xml` (frontend plugin), `package.json`, `package-lock.json`, `angular.json`, `tsconfig*.json`, `src/main/angular/**` (whatever `ng update` migrations touch)

**Interfaces:**
- Consumes: none from earlier tasks besides a green build.

- [ ] **Step 1: Bump Node in the Maven build**

`frontend-maven-plugin` → `2.0.2`, `nodeVersion` → `v24.24.0`, `nodeDownloadRoot` → `https://nodejs.org/dist/`. Local Node is v24.21 (satisfies Angular 22's `^24.15.0`).

- [ ] **Step 2: Step through Angular majors**

For each `N` in 19, 20, 21, 22, run:

```bash
npx ng update @angular/core@N @angular/cli@N
npm run build
```

Expected after each: `ng update` completes its migrations and `npm run build` ends with "Application bundle generation complete". Accept the optional migrations `ng update` offers for: the `@angular/build` application builder, control-flow syntax, and standalone defaults. Decline anything that changes behavior (e.g. zoneless change detection). `ng update` needs a clean tree — commit each major locally (`git commit -m "Angular N"`), squash at Step 5.

- [ ] **Step 3: Fix the NG8107 warning**

`src/main/angular/app/standings/standings.component.html:19` — `expandCollapseRows?.get(index)` → `expandCollapseRows.get(index)` if the compiler still flags it.

- [ ] **Step 4: Verify**

Run: `./mvnw clean verify` → `BUILD SUCCESS`, contract test 6/6.
Then repeat Task 1 Step 4 writing `$BASELINE/standings-after-angular.png` and `-mobile.png`. Open the before and after images side by side: same layout, fonts, colors, icons, header/footer. Numbers may differ (live standings changed); layout must not.

- [ ] **Step 5: Commit**

Squash the per-major commits into one:

```bash
git reset --soft <commit before Step 2>
git add -- pom.xml package.json package-lock.json angular.json tsconfig.json tsconfig.app.json tsconfig.spec.json src/main/angular
git commit -m "Upgrade to Angular 22 and Node 24"
```

---

### Task 5: Tailwind 4

**Files:**
- Modify: `package.json`, `package-lock.json`, `angular.json` (styles path, build + test)
- Rename: `src/main/angular/styles.scss` → `src/main/angular/styles.css` (it uses no Sass features; Tailwind 4 doesn't support Sass preprocessing)
- Create: `.postcssrc.json`
- Delete: `tailwind.config.js`
- Modify: templates the upgrade tool rewrites

- [ ] **Step 1: Run the official upgrade tool**

Run (clean tree): `npx @tailwindcss/upgrade`
Expected: renamed utilities rewritten in `src/main/angular/**/*.html`/`.ts` and a compat layer for the old default border colour. Review its diff.

- [ ] **Step 2: Wire Tailwind 4 into Angular**

- Dependencies: `tailwindcss@^4.3`, `@tailwindcss/postcss`, `postcss`; remove `autoprefixer`.
- `.postcssrc.json`: `{ "plugins": { "@tailwindcss/postcss": {} } }`.
- `styles.css`: replace the three `@tailwind` lines with `@import "tailwindcss";` and a `@theme` block setting `--font-sans: "Proxima Nova", ui-sans-serif, system-ui, sans-serif, "Apple Color Emoji", "Segoe UI Emoji", "Segoe UI Symbol", "Noto Color Emoji";` (replaces `tailwind.config.js`'s `fontFamily.sans`). Keep the custom classes and keyframes below unchanged.
- `angular.json`: both `styles` entries → `src/main/angular/styles.css`.
- Delete `tailwind.config.js` (if the upgrade tool hasn't already).

- [ ] **Step 3: Verify**

Run: `./mvnw clean verify` → `BUILD SUCCESS`, contract test 6/6.
Repeat Task 1 Step 4 → `$BASELINE/standings-after-tailwind.png` / `-mobile.png`. Compare with `standings-before*.png`: borders, shadows, rounding, font, spacing and hot/cold icons look the same.

- [ ] **Step 4: Commit**

```bash
git add -A -- package.json package-lock.json angular.json .postcssrc.json tailwind.config.js src/main/angular
git commit -m "Upgrade to Tailwind 4"
```

---

### Task 6: Docker smoke test, docs, hand-off

**Files:**
- Modify: `CLAUDE.md` (Angular 18 → 22, Node v22.9.0 → v24.24.0, "Alpine JRE 21" → 25; mention JDK 25 for local builds)

- [ ] **Step 1: Docker smoke test**

```bash
./mvnw clean install
docker build -t overunderleague:upgrade .
docker run -d --name oul-upgrade -p 8080:8080 overunderleague:upgrade
```

Wait for `curl -sf localhost:8080/actuator/health`, then `curl -s localhost:8080/api/user-scores | python3 -m json.tool | head`.
Expected: 8 users with real (non-zero) team records — proves the Bell Media feed is reachable and deserializes in the image. `docker exec oul-upgrade sh -c 'ps aux | grep -c [c]hrom'` prints `0` (no Chrome started). On failure, `docker logs oul-upgrade`. Then `docker rm -f oul-upgrade`.

- [ ] **Step 2: Update `CLAUDE.md`** with the versions above, and the data source: standings come from `integration/bellmediaclient` (Bell Media JSON feed behind TSN's standings page), selected in `NbaStandingsProviderConfiguration`; the TSN Selenium scraper is a fallback.

- [ ] **Step 3: Final verification**

Run: `./mvnw clean verify` → `BUILD SUCCESS`. `git status` clean apart from the `CLAUDE.md` change.

- [ ] **Step 4: Commit**

```bash
git add -- CLAUDE.md
git commit -m "Update CLAUDE.md for upgraded stack"
```

- [ ] **Step 5: Hand-off** — run the app locally for Jim to look at the standings page. Show the before/after screenshots. Don't merge or push to `master`.
