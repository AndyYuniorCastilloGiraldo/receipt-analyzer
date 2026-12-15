import { Component, input } from '@angular/core';

export type AppIconName =
  | 'sun'
  | 'moon'
  | 'home'
  | 'receipt'
  | 'box'
  | 'chart'
  | 'user'
  | 'logout'
  | 'arrow-left'
  | 'arrow-right'
  | 'check'
  | 'alert'
  | 'info'
  | 'shield'
  | 'upload'
  | 'trash'
  | 'search'
  | 'sparkles';

@Component({
  selector: 'app-icon',
  standalone: true,
  template: `
    <svg
      aria-hidden="true"
      fill="none"
      focusable="false"
      stroke="currentColor"
      stroke-linecap="round"
      stroke-linejoin="round"
      stroke-width="1.75"
      viewBox="0 0 24 24"
    >
      @switch (name()) {
        @case ('sun') {
          <circle cx="12" cy="12" r="4" />
          <path d="M12 2v2m0 16v2M4.93 4.93l1.42 1.42m11.3 11.3 1.42 1.42M2 12h2m16 0h2M4.93 19.07l1.42-1.42m11.3-11.3 1.42-1.42" />
        }
        @case ('moon') {
          <path d="M20.2 15.4A8.5 8.5 0 0 1 8.6 3.8 8.5 8.5 0 1 0 20.2 15.4Z" />
        }
        @case ('home') {
          <path d="m3 10 9-7 9 7v10a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z" />
        }
        @case ('receipt') {
          <path d="M5 3h14v18l-3-2-4 2-4-2-3 2zM8 8h8M8 12h8M8 16h4" />
        }
        @case ('box') {
          <path d="m12 3 9 5-9 5-9-5 9-5ZM3 8v9l9 5 9-5V8m-9 5v9" />
        }
        @case ('chart') {
          <path d="M4 19V5m0 14h17M8 15l4-4 3 2 5-6" />
        }
        @case ('user') {
          <circle cx="12" cy="8" r="4" />
          <path d="M4 21a8 8 0 0 1 16 0" />
        }
        @case ('logout') {
          <path d="M10 17l5-5-5-5m5 5H3m9-9h7a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-7" />
        }
        @case ('arrow-left') {
          <path d="m14 18-6-6 6-6M8 12h12" />
        }
        @case ('arrow-right') {
          <path d="m10 18 6-6-6-6m6 6H4" />
        }
        @case ('check') {
          <path d="m5 12 4 4L19 6" />
        }
        @case ('alert') {
          <path d="M10.3 3.9 2.8 17a2 2 0 0 0 1.7 3h15a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0ZM12 9v4m0 4h.01" />
        }
        @case ('info') {
          <circle cx="12" cy="12" r="9" />
          <path d="M12 11v5m0-8h.01" />
        }
        @case ('shield') {
          <path d="M12 22s8-4 8-11V5l-8-3-8 3v6c0 7 8 11 8 11Z" />
          <path d="m9 12 2 2 4-4" />
        }
        @case ('upload') {
          <path d="M12 16V4m-5 5 5-5 5 5M4 20h16" />
        }
        @case ('trash') {
          <path d="M3 6h18m-2 0-1 14H6L5 6m4 0V4h6v2m-5 4v6m4-6v6" />
        }
        @case ('search') {
          <circle cx="10.8" cy="10.8" r="6.8" />
          <path d="m16 16 5 5" />
        }
        @case ('sparkles') {
          <path d="m12 3 1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8L12 3Zm7 12 .9 2.1L22 18l-2.1.9L19 21l-.9-2.1L16 18l2.1-.9L19 15Z" />
        }
      }
    </svg>
  `,
  styles: `
    :host {
      display: inline-flex;
      flex: 0 0 auto;
      height: 1.25em;
      width: 1.25em;
    }

    svg {
      height: 100%;
      width: 100%;
    }
  `
})
export class AppIconComponent {
  readonly name = input.required<AppIconName>();
}
