
import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import {
  Observable,
  tap,
  map,
  catchError,
  of,
  switchMap,
  finalize
} from 'rxjs';
import { environment } from '../../enviroments/enviroment.dev';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  accessToken: string;
  expiresInSeconds: number;
  userId: number;
  email: string;
  fullName: string;
  role: string;
  departmentId: number | null;
}

export interface CurrentUser {
  id: number;
  email: string;
  fullName: string;
  role: string;
  departmentId: number | null;
}

interface RefreshResponse {
  accessToken: string;
  expiresInSeconds: number;
}

@Injectable({
  providedIn: 'root'
})
export class Auth {
  private readonly apiUrl = environment.apiUrl + '/auth';

  private accessToken: string | null = null;

  private readonly currentUserSignal =
    signal<CurrentUser | null>(null);

  readonly currentUser = this.currentUserSignal.asReadonly();

  constructor(private readonly http: HttpClient) {}

  login(credentials: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(
      `${this.apiUrl}/login`,
      credentials,
      { withCredentials: true }
    ).pipe(
      tap(response => {
        this.accessToken = response.accessToken;

        this.currentUserSignal.set({
          id: response.userId,
          email: response.email,
          fullName: response.fullName,
          role: response.role,
          departmentId: response.departmentId
        });
      })
    );
  }

  getMe(): Observable<CurrentUser> {
    return this.http.get<CurrentUser>(
      `${this.apiUrl}/me`
    );
  }

  restoreSession(): Observable<boolean> {
    return this.http.post<RefreshResponse>(
      `${this.apiUrl}/refresh`,
      {},
      { withCredentials: true }
    ).pipe(
      switchMap(response => {
        this.accessToken = response.accessToken;

        return this.getMe().pipe(
          tap(user => {
            this.currentUserSignal.set(user);
          }),
          map(() => true)
        );
      }),
      catchError(() => {
        this.accessToken = null;
        this.currentUserSignal.set(null);

        return of(false);
      })
    );
  }

  getAccessToken(): string | null {
    return this.accessToken;
  }

  isAuthenticated(): boolean {
    return this.accessToken !== null;
  }

  logout():Observable<void>{
    return this.http.post<void>(`${this.apiUrl}/logout`,{},{withCredentials: true}).pipe(
      finalize(()=>{
      this.accessToken = null,
      this.currentUserSignal.set(null)

    })
  )}
}
