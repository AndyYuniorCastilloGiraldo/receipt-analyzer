import { Directive, ElementRef, OnDestroy, OnInit, Renderer2, inject } from '@angular/core';

@Directive({
  selector: '[appReveal]',
  standalone: true
})
export class RevealDirective implements OnInit, OnDestroy {
  private readonly element = inject(ElementRef<HTMLElement>);
  private readonly renderer = inject(Renderer2);
  private observer?: IntersectionObserver;

  ngOnInit(): void {
    const host = this.element.nativeElement;
    this.renderer.addClass(host, 'reveal-ready');

    if (typeof IntersectionObserver === 'undefined') {
      this.renderer.addClass(host, 'is-revealed');
      return;
    }

    this.observer = new IntersectionObserver((entries) => {
      for (const entry of entries) {
        if (entry.isIntersecting) {
          this.renderer.addClass(host, 'is-revealed');
          this.observer?.unobserve(host);
          break;
        }
      }
    }, { threshold: 0.12, rootMargin: '0px 0px -32px 0px' });

    this.observer.observe(host);
  }

  ngOnDestroy(): void {
    this.observer?.disconnect();
  }
}
