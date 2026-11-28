import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-feature-page',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './feature-page.component.html',
  styleUrl: './feature-page.component.scss'
})
export class FeaturePageComponent {
  readonly title = input.required<string>();
  readonly description = input.required<string>();
}
