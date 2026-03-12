import { Routes } from '@angular/router';
import { authGuard } from './guards/auth.guard';

export const routes: Routes = [
    {
        path: '',
        loadComponent: () => import('./pages/landing-page/landing-page.component').then(m => m.LandingPageComponent)
    },
    {
        path: 'login',
        loadComponent: () => import('./pages/login/login.component').then(m => m.LoginComponent)
    },
    {
        path: 'signup',
        loadComponent: () => import('./pages/signup/signup.component').then(m => m.SignupComponent)
    },
    {
        path: 'dashboard',
        canActivate: [authGuard],
        loadComponent: () => import('./pages/dashboard/dashboard.component').then(m => m.DashboardComponent)
    },
    {
        path: 'jobs',
        loadComponent: () => import('./pages/job-list/job-list.component').then(m => m.JobListComponent)
    },
    {
        path: 'jobs/:id',
        loadComponent: () => import('./pages/job-details/job-details.component').then(m => m.JobDetailsComponent)
    },
    {
        path: 'resume',
        canActivate: [authGuard],
        loadComponent: () => import('./pages/resume-upload/resume-upload.component').then(m => m.ResumeUploadComponent)
    },
    {
        path: 'applications',
        canActivate: [authGuard],
        loadComponent: () => import('./pages/application-tracker/application-tracker.component').then(m => m.ApplicationTrackerComponent)
    },
    {
        path: 'profile',
        canActivate: [authGuard],
        loadComponent: () => import('./pages/profile/profile.component').then(m => m.ProfileComponent)
    },
    {
        path: 'connect-platforms',
        canActivate: [authGuard],
        loadComponent: () => import('./pages/connect-platforms/connect-platforms.component').then(m => m.ConnectPlatformsComponent)
    },
    {
        path: 'job-preferences',
        canActivate: [authGuard],
        loadComponent: () => import('./pages/job-preferences/job-preferences.component').then(m => m.JobPreferencesComponent)
    },
    {
        path: '**',
        redirectTo: ''
    }
];
