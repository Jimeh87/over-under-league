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
  channel under it; a pulsing red dot and the period once live; "Final" when done),
  then a two-line scoreboard — away team over home team — with names beside the team they cheer
  for. Each name carries its signed value and, beneath it in small grey, the pick(s) behind it.
- No expand/collapse. A finished game greys out the losing team and its names.
- Phones: names stack under one another. Wider screens: one grid per game with a column per
  name, each as wide as its widest entry, so names in a game line up across both teams.
- If no game today involves a pick (or there are no games), the section says "No games with
  league picks today."

## UI review follow-ups (Impeccable critique, 2026-12-19 — Jim chose "everything", with two calls)
- **Values stay unrounded with no label about rounding** (Jim: leave it). The standings keep whole numbers.
- **Live games show only the period** ("Q3", "Half", "End Q3", "OT"), no game clock and no auto-refresh
  (Jim's call), so a stale page never looks wrong. The server shortens the feed's live status text.
- Section name stays **Upcoming Games** (Jim named it; the review's "Today's Games" suggestion not applied).
- Four or more names on one side: that game uses the stacked (phone) layout on wide screens too, so nothing
  overflows the page.
- Finished games: winner marked with a small check icon and screen-reader text "won"/"lost"; losing side in
  gray-500 (not gray-400) so it stays readable; winner team stays near-black.
- Contrast: TV channel label gray-500; the site-wide negative red becomes Tailwind red-700 (affects the
  standings too).
- Live text in dark grey with only the dot red, so red keeps one meaning (negative points).
- Header gets a right-aligned "Pts if they win" label; each value has screen-reader text "points if <team> win".
- Semantics: the section title is an `<h2>` (same look); each side's names are a labelled list ("If Bulls win").
- Error: if the schedule can't be fetched, the section keeps its header and shows "Couldn't load today's games."
  (replaces "section shows nothing"). Loading: header plus "Loading today's games…". Empty/error/loading rows
  use the same small text as game rows.
- Pick line includes the line ("Trail Blazers Under 40.5") and may wrap on phones.
- Colour comes from the rounded value; a value that rounds to 0.0 is neutral and unsigned.
- Team names semibold and darkest; member names medium weight.
- On phones the status column is sized so the team column lines up with the standings' name column.
- Order: live games first, then upcoming by start time, then finished.
- A tab left open past midnight reloads the games when you come back to it on a new day.
- "This is me": tap your name in Upcoming Games to highlight your entries (stored on that device; tap again
  to clear).

## Layout revision: matchup cards (Jim chose option B of five, 2026-12-19)

The first build felt messy: names started at a different spot in each game, pick lines were nearly as loud as names, and a team name stood alone. Of five mockups (tidy rows, matchup cards, chips, scoreboard, member table) Jim picked matchup cards, with one condition: names must line up even when someone has two picks.

- Each game is a bordered card: a grey bar with time or status (and TV for games not yet final), then the away and home teams side by side, at every width.
- Under each team name: record (bold), line and pace, e.g. "16–11 · line 40.5 · pace 49". Pace is the record carried over 82 games, rounded half up; it is left out before a team's first game, and the record is left out if the standings have no row for the team. The API sends these per side (`wins`, `losses`, `winOverUnder`, `projectedWins`).
- The team's people are listed beneath it. Both teams share rows (CSS subgrid), so a person with two picks makes the row taller on both sides and the next names stay level. Each side stays its own list in reading order for screen readers.
- Values sit at the right of each name on wider screens and right after the name on phones. A side nobody is cheering for says "Nobody".

## Left to the builder (my calls, flag if wrong)
- Cache the schedule for 5 minutes per date.
- Live/final detection from the feed's `statusId` (1 pre-game, 4 final; postponed/cancelled/suspended by
  status text), everything else live.
- "This is me" highlight: a light grey-50 background and darker name on the chosen person's entries.
