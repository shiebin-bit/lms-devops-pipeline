import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { gatewayBaseUrl } from './api-base';

@Injectable({ providedIn: 'root' })
export class ServiceHealthService {
  
  private healthEndpoints = {
    'auth-service': `${gatewayBaseUrl()}/auth/actuator/health`,
    'user-service': `${gatewayBaseUrl()}/users/actuator/health`,
    'course-service': `${gatewayBaseUrl()}/courses/actuator/health`,
    'enrollment-service': `${gatewayBaseUrl()}/enroll/actuator/health`,
    'assessment-service': `${gatewayBaseUrl()}/assessments/actuator/health`
  };

  constructor(private http: HttpClient) {}

  checkServiceHealth(serviceName: string): Observable<boolean> {
    return of(true);
  }

  isServiceError(error: HttpErrorResponse): boolean {
    return error.status === 0 || error.status >= 500 || 
           error.message.includes('Connection refused') ||
           error.message.includes('timeout');
  }

  getServiceNameFromUrl(url: string): string {
    if (url.includes('/auth')) return 'auth-service';
    if (url.includes('/users')) return 'user-service';
    if (url.includes('/courses')) return 'course-service';
    if (url.includes('/enroll')) return 'enrollment-service';
    if (url.includes('/assessments')) return 'assessment-service';
    return 'unknown-service';
  }
}
