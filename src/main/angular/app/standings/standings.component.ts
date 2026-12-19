import {Component, Input, QueryList, ViewChildren, ChangeDetectionStrategy} from '@angular/core';
import {HotColdIconComponent} from "../hot-cold-icon/hot-cold-icon.component";
import { NgClass, TitleCasePipe } from "@angular/common";
import {SvgComponent} from "../svg/svg.component";
import {WholeNumberPipe} from "../whole-number.pipe";
import {UserStanding} from "../service/user-standing.interface";
import {ExpandCollapseRowDirective} from "../expand-collapse-row.directive";

@Component({
    selector: 'app-standings',
    imports: [
    HotColdIconComponent,
    SvgComponent,
    TitleCasePipe,
    WholeNumberPipe,
    ExpandCollapseRowDirective,
    NgClass
],
    templateUrl: './standings.component.html',
    styleUrl: './standings.component.scss',
    changeDetection: ChangeDetectionStrategy.Eager
})
export class StandingsComponent {

    @Input()
    standings!: UserStanding[];

    @ViewChildren(ExpandCollapseRowDirective)
    expandCollapseRows!: QueryList<ExpandCollapseRowDirective>;

    private collapseAll() {
        this.expandCollapseRows.forEach(row => row.collapse())
    }

    private expandAll() {
        this.expandCollapseRows.forEach(row => row.expand())
    }

    allExpanded(): boolean {
        if (!this.expandCollapseRows) {
            return false;
        }

        for (let i = 0; i < this.expandCollapseRows?.length; i++) {
            if (!this.expandCollapseRows.get(i)?.isExpanded()) {
                return false;
            }
        }

        return true;
    }

    expandCollapseAll() {
        if (this.allExpanded()) {
            this.collapseAll();
        } else {
            this.expandAll();
        }
    }
}
