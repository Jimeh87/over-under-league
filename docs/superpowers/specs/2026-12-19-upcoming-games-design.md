# Upcoming Games — design

## Intent
Give the league a reason to check the site before games, not just after: for today's NBA
games, show who in the league is cheering for which side and what each result is worth to
them. Picks score as wins above (Over) or below (Under) the pace their line implies, so every
game nudges someone's total, and some games are head-to-head (the Spurs are Mark's Over and
Justin's Under; the 76ers and Pacers are also picked twice).

## Goals
- A section titled **Upcoming Games** below the standings, showing today's games (finished ones
  included); at midnight it moves on to the new day's games.
- For each game with at least one pick involved: teams, start time, TV channel, and two sides —
  who wants the away team to win and who wants the home team to win — each player listed with
  their pick and what that result is worth to them.

## Non-goals
- No live scores, box scores, or more than one day; no link to the next day.
- No change to how standings or points are calculated.

## Anti-goals
- The standings page gets slower or breaks when the schedule feed is down.
- Point values that disagree with how the standings actually score.

## Approaches
1. **Backend builds the games list (chosen by Jim).** Spring fetches the Bell Media schedule
   (as it already fetches standings), joins it with picks and lines, computes each result's
   value next to the existing scoring code, and serves `/api/upcoming-games`. One copy of the
   maths, pinned by the API contract test, cached server-side.
2. Backend proxies the raw schedule and Angular does the joining and maths — duplicates the
   scoring logic in TypeScript.
3. Browser calls Bell Media directly — ruled out (cross-site blocking, couples the page to
   their format).

## Decided
- **Source:** `https://next-gen.sports.bellmedia.ca/v2/schedule/sports/basketball/leagues/nba?brand=tsn&lang=en&grouping=<date>&nbDaysOrWeeksToShow=<n>`
  (no auth). Response is keyed by date; each event has `dateGMT`, `status`/`statusId`,
  `broadcast`, `top` (away) and `bottom` (home) with `seoIdentifier` matching `Team.tsnSlug`.
- **Which day:** today's date, as the viewer's own calendar shows it (the page sends its local date
  to the API). Only regular-season games count.
- **Sides:** an Over pick cheers for its team; an Under pick cheers for its team's opponent.
- **Value of a result,** for a pick on a team with line `L` (82-game season): if the team wins,
  Over gains `1 − L/82`; if it loses, Under gains `L/82`. Shown to one decimal, on the side the
  player is cheering for.
- Games no one has a stake in are left out. Times shown in the viewer's local time zone.
- Built test-first; the new endpoint joins `ApiContractTest`.

## Left to the builder (my calls, flag if wrong)
- Show only the gain for the side a player cheers for, not the matching cost of the other result.
- If no game today involves a pick (or there are no games), show a one-line "No games with league
  picks today".
- If the schedule can't be fetched, the section shows nothing; the standings load as usual.
- Show the feed's status text (e.g. "Final", "Q3") in place of the start time once a game starts.
- Cache the schedule for 5 minutes per date.
