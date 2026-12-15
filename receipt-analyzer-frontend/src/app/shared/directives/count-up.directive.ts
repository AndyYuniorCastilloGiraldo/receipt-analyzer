import { Directive, ElementRef, Input, OnChanges, OnDestroy, Renderer2, SimpleChanges, inject } from '@angular/core';

@Directive({
  selector: '[appCountUp]',
  standalone: true
})
export class CountUpDirective implements OnChanges, OnDestroy {
  @Input() appCountUp: number | null = 0;
  @Input() countUpCurrency?: string;

  private readonly element = inject(ElementRef<HTMLElement>);
  private readonly renderer = inject(Renderer2);
  private frameId?: number;

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['appCountUp'] || changes['countUpCurrency']) {
      this.animateTo(this.appCountUp ?? 0);
    }
  }

  ngOnDestroy(): void {
    if (this.frameId !== undefined) {
      cancelAnimationFrame(this.frameId);
    }
  }

  private animateTo(target: number): void {
    if (this.frameId !== undefined) {
      cancelAnimationFrame(this.frameId);
      this.frameId = undefined;
    }

    const finalValue = Number.isFinite(target) ? target : 0;
    this.renderer.setAttribute(this.element.nativeElement, 'aria-label', this.format(finalValue));

    if (
      typeof requestAnimationFrame === 'undefined' ||
      (typeof matchMedia !== 'undefined' && matchMedia('(prefers-reduced-motion: reduce)').matches)
    ) {
      this.renderer.setProperty(this.element.nativeElement, 'textContent', this.format(finalValue));
      return;
    }

    const startedAt = performance.now();
    const duration = 760;
    const update = (now: number): void => {
      const progress = Math.min((now - startedAt) / duration, 1);
      const eased = 1 - Math.pow(1 - progress, 3);
      this.renderer.setProperty(this.element.nativeElement, 'textContent', this.format(finalValue * eased));
      if (progress < 1) {
        this.frameId = requestAnimationFrame(update);
      } else {
        this.frameId = undefined;
      }
    };

    this.frameId = requestAnimationFrame(update);
  }

  private format(value: number): string {
    if (this.countUpCurrency) {
      return new Intl.NumberFormat('es-PE', {
        style: 'currency',
        currency: this.countUpCurrency,
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
      }).format(value);
    }

    return new Intl.NumberFormat('es-PE', { maximumFractionDigits: 0 }).format(Math.round(value));
  }
}
