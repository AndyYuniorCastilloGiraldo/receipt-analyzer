import { DOCUMENT } from '@angular/common';
import { computed, effect, inject, Injectable, signal } from '@angular/core';

export type AppTheme = 'light' | 'dark';

type ViewTransitionDocument = Document & {
  startViewTransition?: (callback: () => void) => { finished: Promise<void> };
};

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
  private transitionTimer?: ReturnType<typeof setTimeout>;

  readonly theme = this.themeState.asReadonly();
  readonly isDark = computed(() => this.themeState() === 'dark');

  constructor() {
    effect(() => {
      this.applyThemeToDocument(this.themeState());
    });
  }

  toggle(): void {
    const nextTheme: AppTheme = this.themeState() === 'dark' ? 'light' : 'dark';
    const doc = this.document as ViewTransitionDocument;
    const prefersReducedMotion =
      typeof window.matchMedia === 'function' &&
      window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    if (!prefersReducedMotion && typeof doc.startViewTransition === 'function') {
      doc.startViewTransition(() => {
        this.themeState.set(nextTheme);
        this.applyThemeToDocument(nextTheme);
      });
      return;
    }

    if (!prefersReducedMotion) {
      this.triggerCssThemeTransition();
    }
    this.themeState.set(nextTheme);
  }

  private applyThemeToDocument(theme: AppTheme): void {
    this.document.documentElement.dataset['theme'] = theme;
    const backgroundColor = this.document.defaultView
      ?.getComputedStyle(this.document.documentElement)
      .getPropertyValue('--bg')
      .trim();
    if (backgroundColor) {
      this.document
        .querySelector<HTMLMetaElement>('meta[name="theme-color"]')
        ?.setAttribute('content', backgroundColor);
    }
    window.localStorage.setItem('receiptly-theme', theme);
  }

  private triggerCssThemeTransition(): void {
    const root = this.document.documentElement;
    root.classList.add('theme-transitioning');
    if (this.transitionTimer !== undefined) {
      clearTimeout(this.transitionTimer);
    }
    this.transitionTimer = setTimeout(() => {
      root.classList.remove('theme-transitioning');
      this.transitionTimer = undefined;
    }, 360);
  }
}
