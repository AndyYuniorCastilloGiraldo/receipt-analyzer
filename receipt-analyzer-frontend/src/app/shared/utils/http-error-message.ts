import { HttpErrorResponse } from '@angular/common/http';
import { ApiResponse } from '../models/api-response.model';

export function httpErrorMessage(error: unknown, fallback: string): string {
  if (!(error instanceof HttpErrorResponse)) {
    return fallback;
  }

  const body = error.error as Partial<ApiResponse<unknown>> | null;
  if (body?.errors && Object.keys(body.errors).length > 0) {
    return Object.entries(body.errors)
      .map(([field, message]) => `${field}: ${message}`)
      .join(' ');
  }
  return body?.message || fallback;
}
