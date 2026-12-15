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
      type="button"
      [attr.aria-label]="theme.isDark() ? 'Cambiar a tema claro' : 'Cambiar a tema oscuro'"
      [attr.aria-pressed]="theme.isDark()"
      [attr.title]="theme.isDark() ? 'Cambiar a tema claro' : 'Cambiar a tema oscuro'"
      (click)="theme.toggle()"
    >
      <app-icon [name]="theme.isDark() ? 'sun' : 'moon'" />
    </button>
  `,
  styles: `
    .theme-toggle {
      align-items: center;
      background: transparent;
      border: 1px solid var(--border);
      border-radius: var(--radius-md);
      color: var(--text);
      cursor: pointer;
      display: inline-flex;
      height: 40px;
      justify-content: center;
      padding: 0;
      transition: background var(--duration-fast), color var(--duration-fast);
      width: 40px;
    }

    .theme-toggle:hover {
      background: var(--surface-2);
    }

    .theme-toggle app-icon {
      transition: transform var(--duration-normal) var(--ease-out);
    }

    .theme-toggle:hover app-icon {
      transform: rotate(20deg);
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
