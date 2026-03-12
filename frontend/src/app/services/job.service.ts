import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AutoApplyResponse, Job, PageResponse } from '../models/models';

@Injectable({ providedIn: 'root' })
export class JobService {
    private apiUrl = `${environment.apiUrl}/jobs`;

    constructor(private http: HttpClient) { }

    getJobs(page = 0, size = 20, keyword?: string, source?: string, days?: number): Observable<PageResponse<Job>> {
        let params = new HttpParams().set('page', page).set('size', size);
        if (keyword) params = params.set('keyword', keyword);
        if (source) params = params.set('source', source);
        if (days) params = params.set('days', days);
        return this.http.get<PageResponse<Job>>(this.apiUrl, { params });
    }

    getJobStats(): Observable<Record<string, number>> {
        return this.http.get<Record<string, number>>(`${this.apiUrl}/stats`);
    }

    getMatchingJobs(page = 0, size = 20): Observable<PageResponse<Job>> {
        const params = new HttpParams().set('page', page).set('size', size);
        return this.http.get<PageResponse<Job>>(`${this.apiUrl}/matching`, { params });
    }

    getJobById(id: string): Observable<Job> {
        return this.http.get<Job>(`${this.apiUrl}/${id}`);
    }

    autoApplyToJob(jobId: string, answers?: Record<string, string>): Observable<AutoApplyResponse> {
        return this.http.post<AutoApplyResponse>(
            `${this.apiUrl}/${jobId}/auto-apply`,
            { answers: answers || {} }
        );
    }

    /** Trigger Naukri job search based on user's resume skills */
    searchNaukriJobs(): Observable<{ message: string; jobsFound: number }> {
        return this.http.post<{ message: string; jobsFound: number }>(`${this.apiUrl}/naukri/search`, {});
    }

    searchLinkedinJobs(): Observable<{ message: string; jobsFound: number }> {
        return this.http.post<{ message: string; jobsFound: number }>(`${this.apiUrl}/linkedin/search`, {});
    }

    searchIndeedJobs(): Observable<{ message: string; jobsFound: number }> {
        return this.http.post<{ message: string; jobsFound: number }>(`${this.apiUrl}/indeed/search`, {});
    }

    refreshJobs(): Observable<{ message: string; jobsFound: number; naukriJobs: number; linkedinJobs: number; indeedJobs: number }> {
        return this.http.post<{ message: string; jobsFound: number; naukriJobs: number; linkedinJobs: number; indeedJobs: number }>(
            `${this.apiUrl}/refresh`,
            {}
        );
    }
}

