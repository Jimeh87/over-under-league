import {Injectable} from '@angular/core';
import {HttpClient} from "@angular/common/http";
import {Observable} from "rxjs";
import {UpcomingGames} from "./upcoming-games.interface";

/** The viewer's own calendar date as YYYY-MM-DD (not toISOString, which is the UTC date). */
export function localDate(now: Date = new Date()): string {
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  return `${now.getFullYear()}-${month}-${day}`;
}

@Injectable({
  providedIn: 'root'
})
export class UpcomingGamesService {

  constructor(private httpClient: HttpClient) { }

  getUpcomingGames(date: string): Observable<UpcomingGames> {
    return this.httpClient.get<UpcomingGames>("/api/upcoming-games", {params: {date}});
  }

}
