import { Pipe, PipeTransform } from '@angular/core';

/**
 * League points with an explicit sign: "+12.6", "−6.8", "0.0". One decimal while the season is on;
 * pass `whole` once it is over, when totals are whole numbers ("+7").
 */
@Pipe({
  standalone: true,
  name: 'points'
})
export class PointsPipe implements PipeTransform {

  transform(value: number | null | undefined, whole = false): string {
    if (value === null || value === undefined || Number.isNaN(value)) {
      return '';
    }
    const text = Math.abs(value).toFixed(whole ? 0 : 1);
    const shownAsZero = Number(text) === 0;
    return shownAsZero ? text : value > 0 ? `+${text}` : `−${text}`;
  }

}
