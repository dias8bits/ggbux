import { Pipe, PipeTransform } from '@angular/core';

const formatter = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 0 });

export function formatCoins(value: number | null | undefined): string {
  return formatter.format(value ?? 0);
}

@Pipe({ name: 'coins' })
export class CoinsPipe implements PipeTransform {
  transform(value: number | null | undefined): string {
    return formatCoins(value);
  }
}
