# Full project upgrade — design

## Intent
Bring the whole project to current versions. The trigger: the dev machine defaults to JDK 25 and
the build no longer compiles there (Lombok 1.18.34 doesn't support it). Beyond that, get off
versions near or past end of support so the project doesn't need attention again for a while.

## Goals
- Java 25 (compile target, Docker runtime, CircleCI image)
- Spring Boot 3.4.1 → 4.2.x, plus Lombok, Selenium, Caffeine, WebDriverManager, Maven plugins and wrapper
  (Selenium/WebDriverManager were later dropped from the build — see Amendments)
- Angular 18 → 22, stepped one major at a time with `ng update`; Node 22.9 → 24 LTS in the Maven build
- Tailwind 3 → 4

## Non-goals
- No feature or behavior changes; no refactors beyond what the upgrades force.
- No changes to the data sources or scoring.

## Anti-goals
- The standings page looks or behaves differently after the upgrade.
- Anything lands on `master` before it has been built, tested and eyeballed locally.

## Constraints
- ~~Deployed image is Alpine + Chromium + ChromeDriver; Selenium scraping must keep working in it.~~
  Superseded — see Amendments.
- CircleCI builds on every push; deploy from DigitalOcean is manual.

## Approaches
1. **Latest everything** (chosen): Boot 4, Angular 22, Tailwind 4, Java 25. Most work, longest runway.
2. Latest within current majors (Boot 3.5, Angular 18 patches, Tailwind 3) + Java 25/Lombok. Quick, but
   lands on versions near or past end of support.

Chosen: 1, agreed by Jim.

## Shape of the work
Branch `upgrade-dependencies`, separate commits, tests + build after each:
1. Java 25, Lombok, Maven plugins/wrapper, Dockerfile and CircleCI images
2. Spring Boot 4 and remaining backend dependencies
3. Angular 18 → 19 → 20 → 21 → 22, Node 24
4. Tailwind 4

Finish by running the app locally and comparing the standings page before merging.
The 2026 season data was committed and pushed to `master` separately (445f67a).

## Left to the builder
Exact patch versions; how to resolve deprecations each upgrade surfaces; whether
`spring-boot-properties-migrator` stays (remove once its warnings are clear).

## Amendments
- **Selenium scrapers excluded from the build (approved by Jim during the upgrade).** The Chrome-based
  scraper used too much memory in production, so standings now come from the Bell Media JSON feed
  (`integration/bellmediaclient`, merged to `master` in 91b8533). The scraper code stays in the source
  but is no longer compiled: the Selenium and WebDriverManager dependencies are commented out in
  `pom.xml`, `maven-compiler-plugin` excludes the scraper packages and tests, scraper config lines are
  commented out, and Chromium is commented out of the `Dockerfile`. The Selenium constraint above and
  the Selenium/WebDriverManager upgrades no longer apply; re-enabling is documented in `pom.xml`.
