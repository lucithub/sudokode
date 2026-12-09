import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthStore } from './auth-store';
import { authInterceptor } from './auth.interceptor';

describe('AuthStore & authInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let authStore: AuthStore;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });

    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    authStore = TestBed.inject(AuthStore);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('omits Authorization header when unauthenticated', () => {
    http.get('/api/v1/games/active').subscribe();

    const req = httpMock.expectOne('/api/v1/games/active');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
  });

  it('attaches Bearer token only to same-origin /api requests', () => {
    authStore.setSession('jwt-token-123', {
      id: 'u-1',
      username: 'sudo_player',
      displayName: 'Sudo Player',
    });

    expect(authStore.isAuthenticated()).toBe(true);
    expect(authStore.currentUser()?.username).toBe('sudo_player');

    http.get('/api/v1/games/active').subscribe();
    const apiReq = httpMock.expectOne('/api/v1/games/active');
    expect(apiReq.request.headers.get('Authorization')).toBe('Bearer jwt-token-123');
    apiReq.flush({});

    http.get('https://cdn.example.com/public.json').subscribe();
    const externalReq = httpMock.expectOne('https://cdn.example.com/public.json');
    expect(externalReq.request.headers.has('Authorization')).toBe(false);
    externalReq.flush({});
  });

  it('clears session when given a blank token', () => {
    authStore.setSession('valid-token', {
      id: 'u-1',
      username: 'sudo_player',
      displayName: 'Sudo Player',
    });
    authStore.setSession('   ', {
      id: 'u-1',
      username: 'sudo_player',
      displayName: 'Sudo Player',
    });

    expect(authStore.isAuthenticated()).toBe(false);
    expect(authStore.currentUser()).toBeNull();
  });
});
