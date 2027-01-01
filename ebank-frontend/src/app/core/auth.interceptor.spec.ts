import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../environments/environment';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';

describe('authInterceptor', () => {
  it('joint le jeton aux appels vers la Gateway et à aucune autre adresse', async () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { isAuthenticated: () => true, token: () => Promise.resolve('JWT') } }
      ]
    });
    const http = TestBed.inject(HttpClient);
    const backend = TestBed.inject(HttpTestingController);

    http.get(environment.gatewayUrl + '/CREDIT-SERVICE/credits').subscribe();
    http.get(environment.gatewayUrl + '.exemple.com/credits').subscribe();
    await new Promise((resolve) => setTimeout(resolve));

    const api = backend.expectOne(environment.gatewayUrl + '/CREDIT-SERVICE/credits');
    expect(api.request.headers.get('Authorization')).toBe('Bearer JWT');
    const other = backend.expectOne(environment.gatewayUrl + '.exemple.com/credits');
    expect(other.request.headers.has('Authorization')).toBeFalse();
  });
});
