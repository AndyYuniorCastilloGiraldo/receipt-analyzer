import { DOCUMENT } from '@angular/common';
import { computed, effect, inject, Injectable, signal } from '@angular/core';

export type AppTheme = 'light' | 'dark';

function initialTheme(document: Document): AppTheme {
  const savedTheme = window.localStorage.getItem('receiptly-theme');
  if (savedTheme === 'light' || savedTheme === 'dark') {
    return savedTheme;
  }

  const appliedTheme = document.documentElement.dataset['theme'];
  if (appliedTheme === 'light' || appliedTheme === 'dark') {
    return appliedTheme;
  }

  return typeof window.matchMedia === 'function' &&
    window.matchMedia('(prefers-color-scheme: dark)').matches
    ? 'dark'
    : 'light';
}

@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly document = inject(DOCUMENT);
  private readonly themeState = signal<AppTheme>(initialTheme(this.document));

  readonly theme = this.themeState.asReadonly();
  readonly isDark = computed(() => this.themeState() === 'dark');

  constructor() {
    effect(() => {
      const theme = this.themeState();
      this.document.documentElement.dataset['theme'] = theme;
      const backgroundColor = this.document.defaultView
        ?.getComputedStyle(this.document.documentElement)
        .getPropertyValue('--bg')
        .trim();
      if (backgroundColor) {
        this.document.querySelector<HTMLMetaElement>('meta[name="theme-color"]')
          ?.setAttribute('content', backgroundColor);
      }
      window.localStorage.setItem('receiptly-theme', theme);
    });
  }

  toggle(): void {
    this.themeState.update((theme) => (theme === 'dark' ? 'light' : 'dark'));
  }
}
