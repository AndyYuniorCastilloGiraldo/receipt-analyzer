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
  | 'plus'
  | 'scan'
  | 'download'
  | 'sparkles';

@Component({
  selector: 'app-brand-logo',
  standalone: true,
  template: `
    <svg
      class="receiptly-wordmark"
      viewBox="0 0 186 38"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      role="img"
      aria-label="receiptly"
    >
      <!-- Geometric lowercase wordmark with organic metaball liquid bridges joining e-c and t-l -->
      <!-- r -->
      <path
        d="M8 29V15.8C8 13.7 9.7 12 11.8 12H16.5V15.4H12.4C11.9 15.4 11.5 15.8 11.5 16.3V29H8Z"
        fill="currentColor"
      />
      <!-- e + liquid bridge into c -->
      <path
        d="M27.8 29.4C22.6 29.4 18.8 25.8 18.8 20.6C18.8 15.4 22.6 11.6 27.6 11.6C32.4 11.6 35.8 15.1 35.8 20.1V21.7H22.4C22.8 24.4 24.9 26.2 27.9 26.2C30.4 26.2 32.1 25.1 33.4 23.6C35.4 21.3 37.9 21.6 40.3 22.7C38.6 26.9 33.6 29.4 27.8 29.4ZM22.5 18.8H32.2C31.8 16.2 30 14.6 27.6 14.6C25 14.6 23 16.3 22.5 18.8Z"
        fill="currentColor"
      />
      <!-- metaball droplet union between e and c -->
      <path
        d="M34.4 22.8C36.9 22.1 39.1 22.1 41.6 22.8C40.1 24.6 40.1 26.2 41.6 27.9C39.1 27.1 36.9 27.1 34.4 27.9C35.8 26.2 35.8 24.6 34.4 22.8Z"
        fill="currentColor"
      />
      <!-- c -->
      <path
        d="M47.8 29.4C42.5 29.4 38.7 25.7 38.7 20.5C38.7 15.3 42.5 11.6 47.8 11.6C51.4 11.6 54.4 13.4 55.6 16.5L52.2 17.9C51.4 15.9 49.8 14.8 47.7 14.8C44.6 14.8 42.4 17.2 42.4 20.5C42.4 23.8 44.6 26.2 47.7 26.2C49.9 26.2 51.6 25.1 52.3 23.1L55.7 24.4C54.5 27.5 51.5 29.4 47.8 29.4Z"
        fill="currentColor"
      />
      <!-- e -->
      <path
        d="M66.8 29.4C61.6 29.4 57.8 25.8 57.8 20.6C57.8 15.4 61.6 11.6 66.6 11.6C71.6 11.6 75.2 15.2 75.2 20.3V21.7H61.4C61.8 24.4 63.9 26.2 66.9 26.2C69.2 26.2 70.9 25.3 71.9 23.9L74.8 25.9C73.1 28.1 70.3 29.4 66.8 29.4ZM61.5 18.8H71.4C71 16.2 69.1 14.6 66.6 14.6C64 14.6 62 16.3 61.5 18.8Z"
        fill="currentColor"
      />
      <!-- i -->
      <circle cx="81" cy="7.5" r="2.2" fill="currentColor" />
      <rect x="79.2" y="12.2" width="3.6" height="16.8" rx="1.8" fill="currentColor" />
      <!-- p -->
      <path
        d="M88.4 35.5V12.2H91.9V14.4C93.2 12.6 95.3 11.6 97.9 11.6C102.7 11.6 106.1 15.3 106.1 20.5C106.1 25.7 102.7 29.4 97.9 29.4C95.4 29.4 93.3 28.4 92 26.7V35.5H88.4ZM97.2 26.2C100.3 26.2 102.4 23.8 102.4 20.5C102.4 17.2 100.3 14.8 97.2 14.8C94.1 14.8 92 17.2 92 20.5C92 23.8 94.1 26.2 97.2 26.2Z"
        fill="currentColor"
      />
      <!-- t + organic metaball bridge into l -->
      <path
        d="M115.6 29.3C112 29.3 110.2 27.4 110.2 23.8V15.4H107.6V12.2H110.2V7.6H113.8V12.2H118.4V15.4H113.8V23.4C113.8 25.3 114.6 26.1 116.4 26.1H118.6V29.3H115.6Z"
        fill="currentColor"
      />
      <!-- metaball droplet union between t and l -->
      <path
        d="M116.8 25.1C119.5 24.4 121.6 24.4 124.2 25.1C122.9 26.6 122.9 27.8 124.2 29.2C121.6 28.5 119.5 28.5 116.8 29.2C118.1 27.8 118.1 26.6 116.8 25.1Z"
        fill="currentColor"
      />
      <!-- l -->
      <rect x="122.8" y="5.8" width="3.7" height="23.2" rx="1.85" fill="currentColor" />
      <!-- y -->
      <path
        d="M135.4 35.5L138.6 28.1L131.6 12.2H135.6L140.4 23.9L145.1 12.2H149L139.2 35.5H135.4Z"
        fill="currentColor"
      />
    </svg>
  `,
  styles: `
    :host {
      color: var(--text);
      display: inline-flex;
      align-items: center;
      line-height: 0;
    }

    .receiptly-wordmark {
      display: block;
      height: 100%;
      width: auto;
    }
  `
})
export class BrandLogoComponent {}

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
        @case ('plus') {
          <path d="M12 5v14M5 12h14" />
        }
        @case ('scan') {
          <path d="M4 7V5a1 1 0 0 1 1-1h2M17 4h2a1 1 0 0 1 1 1v2M20 17v2a1 1 0 0 1-1 1h-2M7 20H5a1 1 0 0 1-1-1v-2M7 12h10" />
        }
        @case ('download') {
          <path d="M12 4v11m-4-4 4 4 4-4M4 19h16" />
        }
        @case ('sparkles') {
          <path d="M12 5v14M5 12h14" />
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
