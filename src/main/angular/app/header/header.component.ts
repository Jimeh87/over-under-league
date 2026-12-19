import { Component, ChangeDetectionStrategy } from '@angular/core';

/**
 * The season a date falls in, e.g. "2026–27". A season is named for the autumn it starts in; until October
 * the site still shows the season just finished.
 */
export function seasonLabel(today = new Date()): string {
    const startYear = today.getMonth() >= 9 ? today.getFullYear() : today.getFullYear() - 1;
    return `${startYear}–${String(startYear + 1).slice(-2)}`;
}

@Component({
    selector: 'app-header',
    imports: [],
    templateUrl: './header.component.html',
    changeDetection: ChangeDetectionStrategy.Eager,
    styleUrl: './header.component.scss'
})
export class HeaderComponent {

    readonly season = seasonLabel();
}
