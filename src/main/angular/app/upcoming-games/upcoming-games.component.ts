import {ChangeDetectionStrategy, Component, computed, inject, input} from '@angular/core';
import {DatePipe, NgClass, TitleCasePipe} from "@angular/common";
import {UpcomingGame, UpcomingGamesState} from "../service/upcoming-games.interface";
import {SvgComponent} from "../svg/svg.component";
import {MeService} from "../service/me.service";

@Component({
    selector: 'app-upcoming-games',
    imports: [DatePipe, NgClass, TitleCasePipe, SvgComponent],
    templateUrl: './upcoming-games.component.html',
    styleUrl: './upcoming-games.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush
})
export class UpcomingGamesComponent {

    state = input.required<UpcomingGamesState>();

    readonly meService = inject(MeService);

    /** The games' calendar date as a local Date, so formatting never shifts it across a time zone. */
    day = computed(() => {
        const [year, month, day] = this.state().date.split('-').map(Number);
        return new Date(year, month - 1, day);
    });

    /** How many name columns a game needs on wider screens: the most names on either side (at least one). */
    nameColumns(game: UpcomingGame): number {
        return Math.max(1, game.away.backers.length, game.home.backers.length);
    }

    /** Four or more names on one side would run past the page as columns, so that game stacks at every width. */
    isStacked(game: UpcomingGame): boolean {
        return this.nameColumns(game) > 3;
    }

    /** One decimal with an explicit sign: "+0.4", "−0.1"; a value that rounds to zero is "0.0". */
    signed(value: number): string {
        const rounded = this.oneDecimal(value);
        const text = Math.abs(rounded).toFixed(1);
        return rounded > 0 ? `+${text}` : rounded < 0 ? `−${text}` : text;
    }

    /** Colour follows the number shown, so "0.0" is never green or red. */
    toneClass(value: number): string {
        const rounded = this.oneDecimal(value);
        return rounded > 0 ? 'positive-number' : rounded < 0 ? 'negative-number' : 'neutral-number';
    }

    private oneDecimal(value: number): number {
        return Math.round(value * 10) / 10;
    }
}
