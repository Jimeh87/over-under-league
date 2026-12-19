import {Component, Input, OnChanges, ChangeDetectionStrategy, signal} from '@angular/core';
import {SafeHtml} from '@angular/platform-browser';
import {SvgService} from "../svg.service";

@Component({
    selector: 'app-svg',
    imports: [],
    changeDetection: ChangeDetectionStrategy.Eager,
    template: `<div [innerHTML]="svgIcon()"></div>`
})
export class SvgComponent implements OnChanges {
    @Input() name?: string;

    /** A signal, so the icon appears when it loads even inside an OnPush parent. */
    svgIcon = signal<SafeHtml | undefined>(undefined);

    constructor(private svgService: SvgService) {
    }

    public ngOnChanges(): void {
        if (!this.name) {
            console.log(`Svg name is missing.`);
            this.svgIcon.set('');
            return;
        }

        this.svgService.get(this.name)
            .subscribe(svgIcon => this.svgIcon.set(svgIcon));
    }

}
