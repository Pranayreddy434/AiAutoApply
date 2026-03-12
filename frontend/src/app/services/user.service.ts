import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { DashboardStats, PageResponse, User } from '../models/models';

@Injectable({ providedIn: 'root' })
export class UserService {
    private apiUrl = `${environment.apiUrl}/users`;

    constructor(private http: HttpClient) { }

    getCurrentUser(): Observable<User> {
        return this.http.get<User>(`${this.apiUrl}/me`);
    }

    updateProfile(user: Partial<User>): Observable<User> {
        return this.http.put<User>(`${this.apiUrl}/me`, user);
    }

    uploadResume(file: File): Observable<User> {
        const formData = new FormData();
        formData.append('file', file);
        return this.http.post<User>(`${this.apiUrl}/me/resume`, formData);
    }

    getDashboardStats(): Observable<DashboardStats> {
        return this.http.get<DashboardStats>(`${this.apiUrl}/me/dashboard`);
    }

    /** Connect Naukri account — stores credentials server-side for auto-apply */
    connectNaukri(naukriEmail: string, naukriPassword: string): Observable<User> {
        return this.http.post<User>(`${this.apiUrl}/me/naukri/connect`, { naukriEmail, naukriPassword });
    }

    /** Remove saved Naukri credentials */
    disconnectNaukri(): Observable<User> {
        return this.http.delete<User>(`${this.apiUrl}/me/naukri/disconnect`);
    }

    /** Fetch decoded Naukri credentials for the quick-launch apply dialog */
    getNaukriCredentials(): Observable<{ email: string; password: string }> {
        return this.http.get<{ email: string; password: string }>(`${this.apiUrl}/me/naukri/credentials`);
    }

    // ── LinkedIn Account Management ───────────────────────────────────────────

    connectLinkedin(email: string, password: string): Observable<User> {
        return this.http.post<User>(`${this.apiUrl}/me/linkedin/connect`, { email, password });
    }

    disconnectLinkedin(): Observable<User> {
        return this.http.delete<User>(`${this.apiUrl}/me/linkedin/disconnect`);
    }

    getLinkedinCredentials(): Observable<{ email: string; password: string }> {
        return this.http.get<{ email: string; password: string }>(`${this.apiUrl}/me/linkedin/credentials`);
    }

    // ── Indeed Account Management ─────────────────────────────────────────────

    connectIndeed(email: string, password: string): Observable<User> {
        return this.http.post<User>(`${this.apiUrl}/me/indeed/connect`, { email, password });
    }

    disconnectIndeed(): Observable<User> {
        return this.http.delete<User>(`${this.apiUrl}/me/indeed/disconnect`);
    }

    getIndeedCredentials(): Observable<{ email: string; password: string }> {
        return this.http.get<{ email: string; password: string }>(`${this.apiUrl}/me/indeed/credentials`);
    }
}
