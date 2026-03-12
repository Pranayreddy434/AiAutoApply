import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { JobService } from '../../services/job.service';
import { ApplicationService } from '../../services/application.service';
import { AuthService } from '../../services/auth.service';
import { AutoApplyQuestion, AutoApplyResponse, Job } from '../../models/models';

@Component({
  selector: 'app-job-details',
  standalone: true,
  imports: [CommonModule, RouterLink, FormsModule],
  template: `
    <div class="page-wrapper">
      <nav class="sidebar">
        <div class="sidebar-logo gradient-text">AutoApply AI</div>

        @if (currentUser) {
          <a routerLink="/dashboard" class="nav-item"><span class="nav-icon">Dashboard</span></a>
          <a routerLink="/jobs" class="nav-item active"><span class="nav-icon">Jobs</span></a>
          <a routerLink="/resume" class="nav-item"><span class="nav-icon">Resume</span></a>
          <a routerLink="/applications" class="nav-item"><span class="nav-icon">Applications</span></a>
          <a routerLink="/connect-platforms" class="nav-item"><span class="nav-icon">Platforms</span></a>
          <a routerLink="/job-preferences" class="nav-item"><span class="nav-icon">Preferences</span></a>
          <a routerLink="/profile" class="nav-item"><span class="nav-icon">Profile</span></a>
          <div class="sidebar-bottom">
            <button class="nav-item logout-btn" (click)="logout()">Logout</button>
          </div>
        } @else {
          <a routerLink="/" class="nav-item"><span class="nav-icon">Home</span></a>
          <a routerLink="/jobs" class="nav-item active"><span class="nav-icon">Browse Jobs</span></a>
          <div class="sidebar-bottom auth-links">
            <a routerLink="/login" class="btn btn-secondary btn-sm">Login</a>
            <a routerLink="/signup" class="btn btn-primary btn-sm">Sign Up</a>
          </div>
        }
      </nav>

      <main class="main-content" style="margin-left:260px;">
        <a routerLink="/jobs" class="back-link">Back to Jobs</a>

        @if (isLoading()) {
          <div class="loading-container">
            <div class="spinner"></div>
            <p>Loading job details...</p>
          </div>
        }

        @if (errorMessage() && !isLoading()) {
          <div class="glass-card error-card">
            <h2>Job not available</h2>
            <p>{{ errorMessage() }}</p>
            <a routerLink="/jobs" class="btn btn-primary btn-sm">Return to Jobs</a>
          </div>
        }

        @if (job() && !isLoading()) {
          <section class="glass-card hero-card">
            <div class="hero-top">
              <div>
                <div class="source-pill" [class.naukri]="job()!.source === 'NAUKRI'">
                  {{ job()!.source }}
                </div>
                <h1>{{ job()!.title }}</h1>
                <p class="company-line">{{ job()!.company }} · {{ job()!.location || 'Location not specified' }}</p>
              </div>

              @if (job()!.matchScore) {
                <div class="match-score" [class]="getScoreClass(job()!.matchScore!)">
                  <span>{{ job()!.matchScore | number:'1.0-0' }}%</span>
                  <small>Match</small>
                </div>
              }
            </div>

            @if (notice()) {
              <div class="notice" [class.success]="notice()!.type === 'success'" [class.error]="notice()!.type === 'error'" [class.info]="notice()!.type === 'info'">
                {{ notice()!.message }}
              </div>
            }

            @if (pendingQuestions().length) {
              <div class="question-panel">
                @for (question of pendingQuestions(); track question.key) {
                  <label class="question-field">
                    <span>{{ question.label }}</span>
                    @if (question.options?.length) {
                      <select
                        [ngModel]="questionAnswers()[question.key] || ''"
                        (ngModelChange)="setQuestionAnswer(question.key, $event)">
                        <option value="">Select an answer</option>
                        @for (option of question.options!; track option) {
                          <option [value]="option">{{ option }}</option>
                        }
                      </select>
                    } @else {
                      <input
                        type="text"
                        [placeholder]="question.label"
                        [ngModel]="questionAnswers()[question.key] || ''"
                        (ngModelChange)="setQuestionAnswer(question.key, $event)" />
                    }
                  </label>
                }
                <button class="btn btn-primary" [disabled]="isApplying()" (click)="submitQuestionAnswers()">
                  Continue Auto Apply
                </button>
              </div>
            }

            <div class="meta-row">
              <span class="meta-chip">{{ job()!.employmentType || 'Employment type not set' }}</span>
              @if (job()!.salaryRange) { <span class="meta-chip">{{ job()!.salaryRange }}</span> }
              @if (job()!.experienceRequired) { <span class="meta-chip">{{ job()!.experienceRequired }}</span> }
              @if (job()!.isRemote) { <span class="meta-chip remote">Remote</span> }
            </div>

            <div class="action-row">
              @if (currentUser) {
                @if (job()!.isApplied) {
                  <button class="btn btn-secondary" disabled>Applied</button>
                } @else if (supportsAutoApply(job()!)) {
                  <button class="btn btn-primary" [disabled]="isApplying()" (click)="autoApply()">
                    @if (isApplying()) { <span class="spinner small"></span> }
                    Auto Apply
                  </button>
                } @else {
                  <button class="btn btn-primary" [disabled]="isApplying()" (click)="quickApply()">
                    @if (isApplying()) { <span class="spinner small"></span> }
                    Quick Apply
                  </button>
                }
              } @else {
                <a routerLink="/login" class="btn btn-primary">Login to Apply</a>
              }

              <a [href]="getExternalJobUrl(job()!)" target="_blank" rel="noopener" class="btn btn-secondary">
                Open Original Job
              </a>
            </div>
          </section>

          <section class="details-grid">
            <div class="glass-card details-card">
              <h3>Job Description</h3>
              <p class="description">{{ job()!.description || 'No description available.' }}</p>
            </div>

            <div class="glass-card details-card">
              <h3>Required Skills</h3>
              <div class="skills-section">
                @for (skill of getTopSkills(job()!.requiredSkills); track skill) {
                  <span class="skill-tag">{{ skill }}</span>
                }
                @if (getTopSkills(job()!.requiredSkills).length === 0) {
                  <p class="muted">No skill list available.</p>
                }
              </div>
            </div>
          </section>
        }
      </main>
    </div>
  `,
  styles: [`
    .main-content { padding: 32px; color: #F0F0FF; }
    .back-link { display:inline-flex; margin-bottom:20px; color:#A0A3C4; text-decoration:none; }
    .hero-card { padding: 28px; margin-bottom: 24px; }
    .hero-top { display:flex; justify-content:space-between; gap:20px; align-items:flex-start; margin-bottom:18px; }
    .hero-top h1 { font-size: 30px; margin: 10px 0 6px; }
    .company-line { color:#A0A3C4; }
    .source-pill {
      display:inline-flex; padding:6px 10px; border-radius:999px;
      background:rgba(108,99,255,0.12); color:#8B85FF; font-size:12px; font-weight:700;
    }
    .source-pill.naukri { background:rgba(255,64,64,0.12); color:#FF6B6B; }
    .match-score {
      min-width:90px; padding:12px 16px; border-radius:14px; text-align:center;
      background:rgba(255,255,255,0.04);
    }
    .match-score span { display:block; font-size:24px; font-weight:800; }
    .match-score.high { border:1px solid rgba(0,212,170,0.35); color:#00D4AA; }
    .match-score.medium { border:1px solid rgba(255,184,0,0.35); color:#FFB800; }
    .match-score.low { border:1px solid rgba(255,107,107,0.35); color:#FF6B6B; }
    .meta-row, .action-row, .skills-section { display:flex; gap:10px; flex-wrap:wrap; }
    .meta-row { margin-bottom: 22px; }
    .meta-chip {
      background:rgba(255,255,255,0.05); padding:8px 12px; border-radius:999px; color:#C8CBE8; font-size:13px;
    }
    .meta-chip.remote { background:rgba(0,212,170,0.12); color:#00D4AA; }
    .details-grid { display:grid; grid-template-columns: 2fr 1fr; gap:24px; }
    .details-card { padding:24px; }
    .description { white-space:pre-wrap; line-height:1.7; color:#D6D9F0; }
    .skill-tag {
      padding:8px 12px; border-radius:999px; background:rgba(108,99,255,0.12);
      border:1px solid rgba(108,99,255,0.2); color:#DCD9FF; font-size:13px;
    }
    .notice {
      margin-bottom: 18px; padding: 12px 14px; border-radius: 12px;
      border:1px solid rgba(255,255,255,0.08);
    }
    .notice.success { background:rgba(0,212,170,0.12); border-color:rgba(0,212,170,0.35); }
    .notice.error { background:rgba(255,107,107,0.12); border-color:rgba(255,107,107,0.35); }
    .notice.info { background:rgba(108,99,255,0.12); border-color:rgba(108,99,255,0.35); }
    .question-panel {
      display:flex; flex-direction:column; gap:12px; margin-bottom:18px;
      padding:16px; border-radius:12px; background:rgba(255,255,255,0.03);
      border:1px solid rgba(255,255,255,0.08);
    }
    .question-field { display:flex; flex-direction:column; gap:6px; color:#D6D9F0; font-size:13px; }
    .question-field input, .question-field select {
      background:rgba(255,255,255,0.05); border:1px solid rgba(255,255,255,0.12);
      color:#F5F6FF; border-radius:10px; padding:10px 12px;
    }
    .loading-container, .error-card {
      display:flex; flex-direction:column; align-items:center; justify-content:center; gap:12px; min-height:280px;
    }
    .error-card { padding:32px; }
    .muted { color:#A0A3C4; }
    .auth-links { padding:20px; display:flex; flex-direction:column; gap:10px; }
    .logout-btn { width:100%; border:none; background:none; cursor:pointer; color:#A0A3C4; font-weight:600; }
    @media (max-width: 960px) {
      .details-grid { grid-template-columns: 1fr; }
      .hero-top { flex-direction:column; }
    }
  `]
})
export class JobDetailsComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private jobService = inject(JobService);
  private applicationService = inject(ApplicationService);
  private authService = inject(AuthService);

  job = signal<Job | null>(null);
  isLoading = signal(true);
  isApplying = signal(false);
  errorMessage = signal('');
  notice = signal<{ type: 'success' | 'error' | 'info'; message: string } | null>(null);
  pendingQuestions = signal<AutoApplyQuestion[]>([]);
  questionAnswers = signal<Record<string, string>>({});

  get currentUser() {
    return this.authService.currentUser();
  }

  ngOnInit() {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) {
      this.errorMessage.set('Job ID is missing.');
      this.isLoading.set(false);
      return;
    }

    this.jobService.getJobById(id).subscribe({
      next: (job) => {
        this.job.set(job);
        this.isLoading.set(false);
      },
      error: () => {
        this.errorMessage.set('Unable to load this job right now.');
        this.isLoading.set(false);
      }
    });
  }

  supportsAutoApply(job: Job): boolean {
    return ['NAUKRI', 'LINKEDIN', 'INDEED'].includes(job.source);
  }

  autoApply() {
    const job = this.job();
    if (!job) return;

    this.isApplying.set(true);
    this.notice.set({ type: 'info', message: `Auto-applying to ${job.title}.` });

    this.jobService.autoApplyToJob(job.id, this.questionAnswers()).subscribe({
      next: (result) => {
        this.isApplying.set(false);
        this.handleAutoApplyResult(result);
      },
      error: (err) => {
        this.isApplying.set(false);
        this.notice.set({ type: 'error', message: err?.error?.message || 'Auto-apply failed.' });
      }
    });
  }

  quickApply() {
    const job = this.job();
    if (!job) return;

    this.isApplying.set(true);
    this.notice.set(null);
    this.applicationService.createApplication(job.id, true).subscribe({
      next: () => {
        this.isApplying.set(false);
        this.job.update(current => current ? { ...current, isApplied: true } : current);
        this.notice.set({ type: 'success', message: 'Application created successfully.' });
      },
      error: (err) => {
        this.isApplying.set(false);
        this.notice.set({ type: 'error', message: err?.error?.message || 'Quick apply failed.' });
      }
    });
  }

  getTopSkills(skills: string | undefined): string[] {
    if (!skills) return [];
    return skills.split(',').map(skill => skill.trim()).filter(Boolean).slice(0, 12);
  }

  getScoreClass(score: number): string {
    if (score >= 80) return 'high';
    if (score >= 60) return 'medium';
    return 'low';
  }

  getExternalJobUrl(job: Job): string {
    if (job.source === 'LINKEDIN') {
      const keywords = encodeURIComponent([job.title, job.company].filter(Boolean).join(' ').trim());
      const location = encodeURIComponent(job.location || '');
      return `https://www.linkedin.com/jobs/search/?keywords=${keywords}&location=${location}&sortBy=DD`;
    }

    return job.jobUrl;
  }

  logout() {
    this.authService.logout();
  }

  setQuestionAnswer(key: string, value: string) {
    this.questionAnswers.update(current => ({ ...current, [key]: value }));
  }

  submitQuestionAnswers() {
    if (this.pendingQuestions().some(question => !(this.questionAnswers()[question.key] || '').trim())) {
      return;
    }
    this.autoApply();
  }

  private handleAutoApplyResult(result: AutoApplyResponse) {
    if (result.status === 'QUESTIONS_REQUIRED') {
      const questions = result.questions || [];
      this.pendingQuestions.set(questions);
      const currentAnswers = { ...this.questionAnswers() };
      questions.forEach(question => {
        if (!(question.key in currentAnswers)) {
          currentAnswers[question.key] = '';
        }
      });
      this.questionAnswers.set(currentAnswers);
      this.notice.set({ type: 'info', message: result.message });
      return;
    }

    this.pendingQuestions.set([]);
    if (result.status === 'SUCCESS' || result.message.toLowerCase().includes('already applied')) {
      this.job.update(current => current ? { ...current, isApplied: true } : current);
    }
    this.notice.set({
      type: result.status === 'SUCCESS'
        ? 'success'
        : result.status === 'ALREADY_APPLIED_OR_EXPIRED' || result.status === 'EXTERNAL_APPLY'
          ? 'info'
          : 'error',
      message: result.message
    });
  }
}
