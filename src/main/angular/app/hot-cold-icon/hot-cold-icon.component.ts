import {Component, Input, ChangeDetectionStrategy} from '@angular/core';
import {TeamTemperature} from "../service/user-standing.interface";
import {SvgComponent} from "../svg/svg.component";


@Component({
    selector: 'app-hot-cold-icon',
    templateUrl: './hot-cold-icon.component.html',
    imports: [
    SvgComponent
],
    changeDetection: ChangeDetectionStrategy.Eager,
    styleUrls: ['./hot-cold-icon.component.scss']
})
export class HotColdIconComponent {

  @Input()
  temp?: TeamTemperature;

}
