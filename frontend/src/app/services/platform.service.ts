import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface PlatformAccount {
    id: string;
    userId: string;
    platformName: 'LINKEDIN' | 'NAUKRI' | 'INDEED';
    username: string;
    lastLoginStatus: string;
    updatedAt: string;
}

@Injectable({
    providedIn: 'root'
})
export class PlatformService {
    private http = inject(HttpClient);
    private apiUrl = `${environment.apiUrl}/platform-accounts`;

    getAccounts(): Observable<PlatformAccount[]> {
        return this.http.get<PlatformAccount[]>(this.apiUrl);
    }

    connect(platformName: string, username: string, password: string): Observable<PlatformAccount> {
        return this.http.post<PlatformAccount>(`${this.apiUrl}/connect`, {
            platformName,
            username,
            password
        });
    }

    disconnect(platformName: string): Observable<void> {
        return this.http.delete<void>(`${this.apiUrl}/${platformName}`);
    }
}
