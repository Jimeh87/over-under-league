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
- For each game with at least one pick involved: start time (and TV channel when the feed has
  one), both teams, and beside each team the league members cheering for it — each with what
  that result is worth to them and the pick(s) behind it.

## Non-goals
- No scores, box scores, or more than one day; no link to the next day.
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
  `broadcastStations[].callLetters` (only for TSN-carried games; `TSNP` shown as "TSN+"),
  `top` (away) and `bottom` (home) with `seoIdentifier` matching `Team.tsnSlug` and `hasWon`.
- **Which day:** today's date, as the viewer's own calendar shows it (the page sends its local date
  to the API). Only regular-season games count.
- **Sides:** an Over pick cheers for its team; an Under pick cheers for its team's opponent.
- **Value of a result,** per league member per side: the net change to their points if that side
  wins, summed over all their picks in the game. One pick on a team with line `L` (82-game
  season) moves an Over pick by `1 − L/82` when the team wins and `−L/82` when it loses; an
  Under pick moves by the negatives of those. Someone with one pick sees a positive number; someone on both sides
  of a game appears under both teams with the same net (positive or negative — e.g. two Overs
  whose lines add up to more than 82 cost a little whoever wins). Kept that way by Jim's choice
  after seeing it; no "either way" row.
- Shown to one decimal with a sign: green when positive, red when negative, grey once a finished
  game's side has lost.
- Games no one has a stake in are left out. Times shown in the viewer's local time zone.
- Built test-first; the new endpoint joins `ApiContractTest`.

## Look (settled with Jim over six mockups)
- A table in the standings' own style: header row "UPCOMING GAMES · SAT, DEC 19" in the column-
  header style, rows divided by the same grey rules, small (text-sm) type.
- Each game is one row: status on the left where the standings show rank (start time, TV
  channel under it; a pulsing red dot and the feed's clock text once live; "Final" when done),
  then a two-line scoreboard — away team over home team — with names beside the team they cheer
  for. Each name carries its signed value and, beneath it in small grey, the pick(s) behind it.
- No expand/collapse. A finished game greys out the losing team and its names.
- Phones: names stack under one another. Wider screens: one grid per game with a column per
  name, each as wide as its widest entry, so names in a game line up across both teams.
- If no game today involves a pick (or there are no games), the section says "No games with
  league picks today."

## Left to the builder (my calls, flag if wrong)
- If the schedule can't be fetched, the section shows nothing; the standings load as usual.
- Cache the schedule for 5 minutes per date.
- Live/final detection from the feed's `statusId`, with its `status` text shown for live games.
