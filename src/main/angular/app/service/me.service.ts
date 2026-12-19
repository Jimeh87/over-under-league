import {Injectable, Signal, signal} from '@angular/core';

const STORAGE_KEY = 'overUnderLeague.me';

/** Which league member is using this device, chosen by tapping their name; kept on this device only. */
@Injectable({
  providedIn: 'root'
})
export class MeService {

  private readonly current = signal<string | null>(MeService.read());

  readonly me: Signal<string | null> = this.current.asReadonly();

  /** Choose this member, or clear the choice if they are already chosen. */
  toggle(userNickname: string): void {
    const next = this.current() === userNickname ? null : userNickname;
    this.current.set(next);
    try {
      if (next === null) {
        localStorage.removeItem(STORAGE_KEY);
      } else {
        localStorage.setItem(STORAGE_KEY, next);
      }
    } catch {
      // Storage can be unavailable (private browsing); the highlight still works until the page reloads.
    }
  }

  private static read(): string | null {
    try {
      return localStorage.getItem(STORAGE_KEY);
    } catch {
      return null;
    }
  }
}
