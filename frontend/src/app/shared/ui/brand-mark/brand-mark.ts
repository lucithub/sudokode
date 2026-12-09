import { ChangeDetectionStrategy, Component, input } from '@angular/core';

@Component({
  selector: 'app-brand-mark',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <svg
      xmlns="http://www.w3.org/2000/svg"
      viewBox="0 0 96 96"
      [attr.width]="size()"
      [attr.height]="size()"
      aria-hidden="true"
      class="shrink-0"
    >
      <rect width="96" height="96" rx="18" fill="#16171A" />
      <rect
        x="8"
        y="8"
        width="80"
        height="80"
        rx="12"
        fill="#1E2025"
        stroke="#2D3139"
        stroke-width="2"
      />
      <g fill="#262930">
        <rect x="14" y="14" width="20" height="20" rx="4" />
        <rect x="38" y="14" width="20" height="20" rx="4" />
        <rect x="62" y="14" width="20" height="20" rx="4" />
        <rect x="14" y="38" width="20" height="20" rx="4" />
        <rect x="62" y="38" width="20" height="20" rx="4" />
        <rect x="14" y="62" width="20" height="20" rx="4" />
        <rect x="38" y="62" width="20" height="20" rx="4" />
        <rect x="62" y="62" width="20" height="20" rx="4" />
      </g>
      <rect x="38" y="38" width="20" height="20" rx="4" fill="#E2B714" />
      <circle cx="24" cy="24" r="3" fill="#E2B714" />
      <circle cx="72" cy="72" r="3" fill="#E2B714" />
    </svg>
  `,
})
export class BrandMark {
  readonly size = input<number>(36);
}
