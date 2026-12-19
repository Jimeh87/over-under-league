import { Pipe, PipeTransform } from '@angular/core';

/** League points to one decimal with an explicit sign: "+12.6", "−6.8", "0.0". */
@Pipe({
  standalone: true,
  name: 'points'
})
export class PointsPipe implements PipeTransform {

  transform(value: number | null | undefined): string {
    if (value === null || value === undefined || Number.isNaN(value)) {
      return '';
    }
    const text = Math.abs(value).toFixed(1);
    const shownAsZero = Number(text) === 0;
    return shownAsZero ? text : value > 0 ? `+${text}` : `−${text}`;
  }

}
