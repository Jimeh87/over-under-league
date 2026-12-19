import {ChangeDetectionStrategy, Component, computed, input} from '@angular/core';
import {DatePipe, NgClass, TitleCasePipe} from "@angular/common";
import {UpcomingGame, UpcomingGamesState} from "../service/upcoming-games.interface";

@Component({
    selector: 'app-upcoming-games',
    imports: [DatePipe, NgClass, TitleCasePipe],
    templateUrl: './upcoming-games.component.html',
    styleUrl: './upcoming-games.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush
})
export class UpcomingGamesComponent {

    state = input.required<UpcomingGamesState>();

    /** The games' calendar date as a local Date, so formatting never shifts it across a time zone. */
    day = computed(() => {
        const [year, month, day] = this.state().date.split('-').map(Number);
        return new Date(year, month - 1, day);
    });

    /** How many name columns a game needs on wider screens: the most names on either side (at least one). */
    nameColumns(game: UpcomingGame): number {
        return Math.max(1, game.away.backers.length, game.home.backers.length);
    }

    /** One decimal with an explicit sign: "+0.4", "−0.1". */
    signed(value: number): string {
        const rounded = Math.round(value * 10) / 10;
        const text = Math.abs(rounded).toFixed(1);
        return rounded > 0 ? `+${text}` : rounded < 0 ? `−${text}` : text;
    }
}
