import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { ApiErrorStore } from './api-error-store';
import { NormalizedApiError, isApiErrorResponse } from './api-error.model';

export const apiErrorInterceptor: HttpInterceptorFn = (req, next) => {
  const errorStore = inject(ApiErrorStore);

  return next(req).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse) {
        errorStore.record(normalizeHttpError(error));
      }
      return throwError(() => error);
    }),
  );
};

function normalizeHttpError(error: HttpErrorResponse): NormalizedApiError {
  if (error.status === 0) {
    return {
      status: 0,
      errorCode: 'NETWORK_UNAVAILABLE',
      message: 'Network connection unavailable.',
      requestId: null,
    };
  }

  if (isApiErrorResponse(error.error)) {
    return {
      status: error.error.status,
      errorCode: error.error.errorCode,
      message: error.error.message,
      requestId: error.error.requestId,
    };
  }

  return {
    status: error.status,
    errorCode: 'UNEXPECTED_HTTP_ERROR',
    message: error.statusText || 'Unexpected server error.',
    requestId: error.headers.get('X-Request-Id'),
  };
}
