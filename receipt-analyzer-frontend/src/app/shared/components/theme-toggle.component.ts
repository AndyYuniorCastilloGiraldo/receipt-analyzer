import { Component, inject } from '@angular/core';
import { AppIconComponent } from './app-icon.component';
import { ThemeService } from '../../core/services/theme.service';

@Component({
  selector: 'app-theme-toggle',
  standalone: true,
  imports: [AppIconComponent],
  template: `
    <button
      class="theme-toggle"
      [class.is-dark]="theme.isDark()"
      type="button"
      [attr.aria-label]="theme.isDark() ? 'Cambiar a tema claro' : 'Cambiar a tema oscuro'"
      [attr.aria-pressed]="theme.isDark()"
      [attr.title]="theme.isDark() ? 'Cambiar a tema claro' : 'Cambiar a tema oscuro'"
      (click)="theme.toggle()"
    >
      <span class="theme-icon-wrap" aria-hidden="true">
        <app-icon class="icon-sun" name="sun" />
        <app-icon class="icon-moon" name="moon" />
      </span>
    </button>
  `,
  styles: `
    .theme-toggle {
      align-items: center;
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: 9999px;
      box-shadow: var(--shadow-soft);
      color: var(--text);
      cursor: pointer;
      display: inline-flex;
      height: 40px;
      justify-content: center;
      padding: 0;
      position: relative;
      transition:
        background-color 350ms cubic-bezier(0.16, 1, 0.3, 1),
        border-color 350ms cubic-bezier(0.16, 1, 0.3, 1),
        color 350ms cubic-bezier(0.16, 1, 0.3, 1),
        transform 220ms cubic-bezier(0.16, 1, 0.3, 1);
      width: 40px;
    }

    .theme-toggle:hover {
      background: var(--surface-2);
      transform: translateY(-1px);
    }

    .theme-toggle:active {
      transform: scale(0.95);
    }

    .theme-icon-wrap {
      align-items: center;
      display: inline-flex;
      height: 20px;
      justify-content: center;
      position: relative;
      width: 20px;
    }

    .icon-sun,
    .icon-moon {
      height: 18px;
      left: 1px;
      position: absolute;
      top: 1px;
      transition:
        opacity 350ms cubic-bezier(0.16, 1, 0.3, 1),
        transform 350ms cubic-bezier(0.16, 1, 0.3, 1);
      width: 18px;
    }

    .theme-toggle:not(.is-dark) .icon-moon {
      opacity: 1;
      transform: rotate(0deg) scale(1);
    }

    .theme-toggle:not(.is-dark) .icon-sun {
      opacity: 0;
      transform: rotate(-90deg) scale(0.5);
    }

    .theme-toggle.is-dark .icon-sun {
      opacity: 1;
      transform: rotate(0deg) scale(1);
    }

    .theme-toggle.is-dark .icon-moon {
      opacity: 0;
      transform: rotate(90deg) scale(0.5);
    }

    .theme-toggle:hover .theme-icon-wrap {
      transform: rotate(15deg);
      transition: transform 350ms cubic-bezier(0.16, 1, 0.3, 1);
    }

    .theme-toggle:focus-visible {
      box-shadow: 0 0 0 3px var(--ring);
      outline: 2px solid var(--primary);
      outline-offset: 2px;
    }
  `
})
export class ThemeToggleComponent {
  protected readonly theme = inject(ThemeService);
}
