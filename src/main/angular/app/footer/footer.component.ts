import {Component, OnInit, ChangeDetectionStrategy} from '@angular/core';
import {ActuatorService} from "../service/actuator.service";
import {Observable} from "rxjs";
import {ActuatorBuild} from "../service/actuator-build.interface";
import { AsyncPipe } from "@angular/common";
import {SvgComponent} from "../svg/svg.component";

@Component({
    selector: 'app-footer',
    templateUrl: './footer.component.html',
    styleUrls: ['./footer.component.scss'],
    changeDetection: ChangeDetectionStrategy.Eager,
    imports: [
    AsyncPipe,
    SvgComponent
]
})
export class FooterComponent implements OnInit {

    build$!: Observable<ActuatorBuild>;

    constructor(private actuatorService: ActuatorService) {
    }

    ngOnInit() {
        this.build$ = this.actuatorService.getBuild();
    }

}
