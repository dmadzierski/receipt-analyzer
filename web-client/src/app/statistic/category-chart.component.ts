import {Component, computed, input, output, signal} from '@angular/core';
import {DecimalPipe, PercentPipe} from '@angular/common';

export interface CategorySlice {
  key: string;
  label: string;
  amount: number;
  color: string;
}

interface SliceArc extends CategorySlice {
  path: string;
  share: number;
}

const CENTER = 100;
const OUTER_RADIUS = 92;
const INNER_RADIUS = 58;

@Component({
  selector: 'app-category-chart',
  imports: [DecimalPipe, PercentPipe],
  templateUrl: './category-chart.component.html',
  styleUrl: './category-chart.component.scss',
})
export class CategoryChartComponent {
  readonly slices = input.required<CategorySlice[]>();
  readonly total = input.required<number>();
  readonly selected = input<string | null>(null);
  readonly selectedChange = output<string | null>();
  readonly hovered = signal<string | null>(null);
  readonly highlighted = computed(() => this.hovered() ?? this.selected());

  toggle(key: string) {
    this.selectedChange.emit(this.selected() === key ? null : key);
  }

  readonly arcs = computed<SliceArc[]>(() => {
    const total = this.total();
    if (total <= 0) return [];
    let start = 0;
    return this.slices().map(slice => {
      const share = slice.amount / total;
      const end = start + share;
      const arc = {...slice, share, path: this.arcPath(start, end)};
      start = end;
      return arc;
    });
  });

  private arcPath(startShare: number, endShare: number) {
    if (endShare - startShare >= 0.9999) {
      return `M ${CENTER - OUTER_RADIUS} ${CENTER} a ${OUTER_RADIUS} ${OUTER_RADIUS} 0 1 0 ${2 * OUTER_RADIUS} 0 `
        + `a ${OUTER_RADIUS} ${OUTER_RADIUS} 0 1 0 ${-2 * OUTER_RADIUS} 0 `
        + `M ${CENTER - INNER_RADIUS} ${CENTER} a ${INNER_RADIUS} ${INNER_RADIUS} 0 1 1 ${2 * INNER_RADIUS} 0 `
        + `a ${INNER_RADIUS} ${INNER_RADIUS} 0 1 1 ${-2 * INNER_RADIUS} 0 Z`;
    }
    const largeArc = endShare - startShare > 0.5 ? 1 : 0;
    const [x1, y1] = this.point(startShare, OUTER_RADIUS);
    const [x2, y2] = this.point(endShare, OUTER_RADIUS);
    const [x3, y3] = this.point(endShare, INNER_RADIUS);
    const [x4, y4] = this.point(startShare, INNER_RADIUS);
    return `M ${x1} ${y1} A ${OUTER_RADIUS} ${OUTER_RADIUS} 0 ${largeArc} 1 ${x2} ${y2} `
      + `L ${x3} ${y3} A ${INNER_RADIUS} ${INNER_RADIUS} 0 ${largeArc} 0 ${x4} ${y4} Z`;
  }

  private point(share: number, radius: number) {
    const angle = share * 2 * Math.PI - Math.PI / 2;
    return [CENTER + radius * Math.cos(angle), CENTER + radius * Math.sin(angle)];
  }
}
