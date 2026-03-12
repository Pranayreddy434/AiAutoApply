import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthResponse, LoginRequest, RegisterRequest, User } from '../models/models';

const TOKEN_KEY = 'autoapply_token';
const REFRESH_KEY = 'autoapply_refresh';
const USER_KEY = 'autoapply_user';

@Injectable({ providedIn: 'root' })
export class AuthService {
    private apiUrl = `${environment.apiUrl}/auth`;
    currentUser = signal<User | null>(this.getStoredUser());

    constructor(private http: HttpClient, private router: Router) { }

    register(request: RegisterRequest): Observable<AuthResponse> {
        return this.http.post<AuthResponse>(`${this.apiUrl}/register`, request).pipe(
            tap(res => this.storeAuth(res))
        );
    }

    login(request: LoginRequest): Observable<AuthResponse> {
        return this.http.post<AuthResponse>(`${this.apiUrl}/login`, request).pipe(
            tap(res => this.storeAuth(res))
        );
    }

    logout(): void {
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(REFRESH_KEY);
        localStorage.removeItem(USER_KEY);
        this.currentUser.set(null);
        this.router.navigate(['/login']);
    }

    isLoggedIn(): boolean {
        return !!this.getToken();
    }

    getToken(): string | null {
        const token = localStorage.getItem(TOKEN_KEY);
        if (!token) {
            return null;
        }

        if (this.isTokenExpired(token)) {
            this.clearAuthState();
            return null;
        }

        return token;
    }

    private storeAuth(auth: AuthResponse): void {
        localStorage.setItem(TOKEN_KEY, auth.accessToken);
        localStorage.setItem(REFRESH_KEY, auth.refreshToken);
        localStorage.setItem(USER_KEY, JSON.stringify(auth.user));
        this.currentUser.set(auth.user);
    }

    private getStoredUser(): User | null {
        const token = localStorage.getItem(TOKEN_KEY);
        if (!token || this.isTokenExpired(token)) {
            this.clearAuthState();
            return null;
        }

        const stored = localStorage.getItem(USER_KEY);
        return stored ? JSON.parse(stored) : null;
    }

    updateStoredUser(user: User): void {
        localStorage.setItem(USER_KEY, JSON.stringify(user));
        this.currentUser.set(user);
    }

    private clearAuthState(): void {
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(REFRESH_KEY);
        localStorage.removeItem(USER_KEY);
        this.currentUser?.set(null);
    }

    private isTokenExpired(token: string): boolean {
        try {
            const payload = JSON.parse(atob(token.split('.')[1]));
            if (!payload?.exp) {
                return false;
            }
            return Date.now() >= payload.exp * 1000;
        } catch {
            return true;
        }
    }
}
