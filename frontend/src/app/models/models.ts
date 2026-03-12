// Models matching backend DTOs

export interface User {
    id: number;
    name: string;
    email: string;
    resumeUrl?: string;
    skills?: string;
    experience?: string;
    jobTitles?: string;
    technologies?: string;
    yearsOfExperience?: number;
    phoneNumber?: string;
    location?: string;
    linkedinUrl?: string;
    githubUrl?: string;
    portfolioUrl?: string;
    role: 'USER' | 'ADMIN';
    autoApplyEnabled: boolean;
    dailyApplyLimit: number;
    createdAt: string;
    naukriEmail?: string;
    naukriConnected?: boolean;
    linkedinEmail?: string;
    linkedinConnected?: boolean;
    indeedEmail?: string;
    indeedConnected?: boolean;
}

export interface AuthResponse {
    accessToken: string;
    refreshToken: string;
    tokenType: string;
    expiresIn: number;
    user: User;
}

export interface LoginRequest {
    email: string;
    password: string;
}

export interface RegisterRequest {
    name: string;
    email: string;
    password: string;
    phoneNumber?: string;
    location?: string;
}

export interface Job {
    id: string;
    title: string;
    company: string;
    description: string;
    requiredSkills: string;
    jobUrl: string;
    source: 'LINKEDIN' | 'INDEED' | 'NAUKRI' | 'ADZUNA' | 'GLASSDOOR' | 'COMPANY_CAREER' | 'MANUAL';
    location: string;
    salaryRange?: string;
    experienceRequired?: string;
    employmentType?: string;
    isRemote: boolean;
    companyLogoUrl?: string;
    postedDate: string;
    matchScore?: number;
    isApplied: boolean;
}

export interface AutoApplyQuestion {
    key: string;
    label: string;
    type: string;
    options?: string[];
    required: boolean;
}

export interface AutoApplyResponse {
    status: string;
    message: string;
    applicationId?: string;
    jobTitle?: string;
    platform?: string;
    url?: string;
    questions?: AutoApplyQuestion[];
}

export interface Application {
    id: string;
    userId: string;
    jobId: string;
    jobTitle: string;
    company: string;
    jobUrl: string;
    companyLogoUrl?: string;
    matchScore: number;
    source?: 'LINKEDIN' | 'INDEED' | 'NAUKRI' | 'ADZUNA' | 'GLASSDOOR' | 'COMPANY_CAREER' | 'MANUAL';
    status: 'PENDING' | 'APPLIED' | 'INTERVIEW' | 'OFFER' | 'REJECTED' | 'WITHDRAWN' | 'AWAITING_APPROVAL';
    appliedDate?: string;
    coverLetter?: string;
    notes?: string;
    interviewDate?: string;
    autoApplied: boolean;
    createdAt: string;
}

export interface DashboardStats {
    totalApplications: number;
    pendingApplications: number;
    appliedApplications: number;
    interviewApplications: number;
    rejectedApplications: number;
    offersReceived: number;
    averageMatchScore: number;
    totalJobsAvailable: number;
    totalMatchingJobs: number;
    recentApplications: Application[];
}

export interface PageResponse<T> {
    content: T[];
    totalElements: number;
    totalPages: number;
    number: number;
    size: number;
}
