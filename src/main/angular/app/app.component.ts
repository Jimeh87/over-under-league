import {Component, OnDestroy, OnInit, ChangeDetectionStrategy, HostListener} from '@angular/core';
import {UserStandingsService} from "./service/user-standings.service";
import {UserStanding} from "./service/user-standing.interface";
import {HeaderComponent} from "./header/header.component";
import {StandingsComponent} from "./standings/standings.component";
import {SvgComponent} from "./svg/svg.component";
import {FooterComponent} from "./footer/footer.component";
import {LOADING_MESSAGES} from "./loading-messages.constants";
import {UpcomingGamesComponent} from "./upcoming-games/upcoming-games.component";
import {localDate, UpcomingGamesService} from "./service/upcoming-games.service";
import {UpcomingGamesState} from "./service/upcoming-games.interface";

@Component({
    selector: 'app-root',
    imports: [HeaderComponent, StandingsComponent, SvgComponent, FooterComponent, UpcomingGamesComponent],
    templateUrl: './app.component.html',
    changeDetection: ChangeDetectionStrategy.Eager,
    styleUrl: './app.component.scss'
})
export class AppComponent implements OnInit, OnDestroy {
    error: boolean = false;
    loading: boolean = true;
    standings: UserStanding[] = [];
    upcomingGames: UpcomingGamesState = {status: 'loading', date: localDate()};
    loadingMessages: string[] = LOADING_MESSAGES;
    currentMessage: string = '';
    private messageInterval?: any;

    constructor(private userStandingsService: UserStandingsService,
                private upcomingGamesService: UpcomingGamesService) {
    }

    ngOnInit(): void {
        this.loading = true;
        this.currentMessage = this.getRandomMessage();
        this.rotateMessages();
        this.loadUpcomingGames();

        this.userStandingsService.getStandings()
            .subscribe({
                next: standings => {
                    this.standings = standings;
                    this.loading = false;
                    this.clearMessageInterval();
                },
                error: err => {
                    this.error = true;
                    this.clearMessageInterval();
                }
            });
    }

    /** A tab left open past midnight shows the new day's games when the viewer comes back to it. */
    @HostListener('document:visibilitychange')
    onVisibilityChange(): void {
        if (document.visibilityState === 'visible' && localDate() !== this.upcomingGames.date) {
            this.loadUpcomingGames();
        }
    }

    private loadUpcomingGames(): void {
        const date = localDate();
        this.upcomingGames = {status: 'loading', date};
        this.upcomingGamesService.getUpcomingGames(date)
            .subscribe({
                next: upcomingGames => this.upcomingGames = {status: 'loaded', date, upcomingGames},
                error: () => this.upcomingGames = {status: 'error', date}
            });
    }

    ngOnDestroy(): void {
        this.clearMessageInterval();
    }

    private rotateMessages(): void {
        this.messageInterval = setInterval(() => {
            if (this.loading) {
                this.currentMessage = this.getRandomMessage();
            } else {
                this.clearMessageInterval();
            }
        }, 3000);
    }

    private getRandomMessage(): string {
        const randomIndex = Math.floor(Math.random() * this.loadingMessages.length);
        return this.loadingMessages[randomIndex];
    }

    private clearMessageInterval(): void {
        if (this.messageInterval) {
            clearInterval(this.messageInterval);
            this.messageInterval = undefined;
        }
    }
}
