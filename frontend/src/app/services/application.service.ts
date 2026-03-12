import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Application, PageResponse } from '../models/models';

@Injectable({ providedIn: 'root' })
export class ApplicationService {
    private apiUrl = `${environment.apiUrl}/applications`;

    constructor(private http: HttpClient) { }

    getApplications(page = 0, size = 20, status?: string): Observable<PageResponse<Application>> {
        let params = new HttpParams().set('page', page).set('size', size);
        if (status) params = params.set('status', status);
        return this.http.get<PageResponse<Application>>(this.apiUrl, { params });
    }

    getApplicationById(id: string): Observable<Application> {
        return this.http.get<Application>(`${this.apiUrl}/${id}`);
    }

    createApplication(jobId: string, generateCoverLetter = true): Observable<Application> {
        const params = new HttpParams().set('jobId', jobId).set('generateCoverLetter', generateCoverLetter);
        return this.http.post<Application>(this.apiUrl, null, { params });
    }

    triggerAutoApply(appId: string): Observable<any> {
        return this.http.post(`${this.apiUrl}/${appId}/auto-apply`, null);
    }

    updateStatus(appId: string, status: string, notes?: string): Observable<Application> {
        return this.http.patch<Application>(`${this.apiUrl}/${appId}/status`, { status, notes });
    }

    generateCoverLetter(jobId: string): Observable<{ coverLetter: string }> {
        const params = new HttpParams().set('jobId', jobId);
        return this.http.post<{ coverLetter: string }>(`${this.apiUrl}/0/cover-letter`, null, { params });
    }

    deleteApplication(id: string): Observable<void> {
        return this.http.delete<void>(`${this.apiUrl}/${id}`);
    }

    /**
     * Trigger backend Playwright automation to log into Naukri and click Apply.
     * Returns { status, message, jobTitle? }
     */
    naukriAutoApply(jobUrl: string): Observable<{ status: string; message: string; jobTitle?: string }> {
        return this.http.post<{ status: string; message: string; jobTitle?: string }>(
            `${environment.apiUrl}/jobs/naukri/auto-apply`,
            { jobUrl }
        );
    }

    linkedinAutoApply(jobUrl: string): Observable<{ status: string; message: string; jobTitle?: string }> {
        return this.http.post<{ status: string; message: string; jobTitle?: string }>(
            `${environment.apiUrl}/jobs/linkedin/auto-apply`,
            { jobUrl }
        );
    }

    indeedAutoApply(jobUrl: string): Observable<{ status: string; message: string; jobTitle?: string }> {
        return this.http.post<{ status: string; message: string; jobTitle?: string }>(
            `${environment.apiUrl}/jobs/indeed/auto-apply`,
            { jobUrl }
        );
    }
}
