import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ApiErrorStore } from './api-error-store';
import { apiErrorInterceptor } from './api-error.interceptor';
import { isApiErrorResponse } from './api-error.model';

describe('ApiErrorStore & apiErrorInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let errorStore: ApiErrorStore;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([apiErrorInterceptor])),
        provideHttpClientTesting(),
      ],
    });

    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    errorStore = TestBed.inject(ApiErrorStore);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('captures typed backend ApiErrorResponse payloads into ApiErrorStore', () => {
    let thrownStatus: number | undefined;

    http.post('/api/v1/games/ranked', {}).subscribe({
      error: (err: { status?: number }) => {
        thrownStatus = err.status;
      },
    });

    const req = httpMock.expectOne('/api/v1/games/ranked');
    req.flush(
      {
        timestamp: '2026-12-07T22:00:00Z',
        status: 409,
        errorCode: 'GAME_VERSION_CONFLICT',
        message: 'Session version mismatch.',
        path: '/api/v1/games/ranked',
        requestId: 'req-abc-123',
        fieldErrors: null,
      },
      { status: 409, statusText: 'Conflict' },
    );

    expect(thrownStatus).toBe(409);
    expect(errorStore.hasError()).toBe(true);
    expect(errorStore.lastError()).toEqual({
      status: 409,
      errorCode: 'GAME_VERSION_CONFLICT',
      message: 'Session version mismatch.',
      requestId: 'req-abc-123',
    });

    errorStore.clear();
    expect(errorStore.hasError()).toBe(false);
  });

  it('normalizes network failures and unstructured server errors', () => {
    http.get('/api/v1/health').subscribe({ error: () => undefined });
    const offlineReq = httpMock.expectOne('/api/v1/health');
    offlineReq.error(new ProgressEvent('error'));

    expect(errorStore.lastError()?.errorCode).toBe('NETWORK_UNAVAILABLE');

    http.get('/api/v1/raw-error').subscribe({ error: () => undefined });
    const rawReq = httpMock.expectOne('/api/v1/raw-error');
    rawReq.flush('Bad Gateway', {
      status: 502,
      statusText: 'Bad Gateway',
      headers: { 'X-Request-Id': 'req-edge-502' },
    });

    expect(errorStore.lastError()).toEqual({
      status: 502,
      errorCode: 'UNEXPECTED_HTTP_ERROR',
      message: 'Bad Gateway',
      requestId: 'req-edge-502',
    });
    expect(isApiErrorResponse(null)).toBe(false);
  });
});
