export interface UpcomingGames {
    date: string;
    games: UpcomingGame[];
}

export interface UpcomingGame {
    startTime: string;
    state: 'SCHEDULED' | 'LIVE' | 'FINAL';
    statusText: string | null;
    broadcast: string | null;
    away: GameSide;
    home: GameSide;
}

export interface GameSide {
    teamNickname: string;
    won: boolean;
    backers: Backer[];
}

/** A league member cheering for this side. */
export interface Backer {
    userNickname: string;
    /** Net change to their points if this side wins, across all their picks in the game (negative when they are on both sides). */
    value: number;
    /** Their picks involved in this game. */
    picks: Pick[];
}

export interface Pick {
    teamNickname: string;
    wager: 'OVER' | 'UNDER';
    winOverUnder: number;
}

/** What the Upcoming Games section shows; `date` is the day asked for (YYYY-MM-DD), so the header shows while loading. */
export type UpcomingGamesState =
  | { status: 'loading'; date: string }
  | { status: 'error'; date: string }
  | { status: 'loaded'; date: string; upcomingGames: UpcomingGames };
