import { Component, OnInit, ChangeDetectionStrategy, signal, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { UserService } from '../../services/user.service';
import { AuthService } from '../../services/auth.service';
import { DashboardStats, Application } from '../../models/models';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="page-wrapper">
      <!-- Sidebar -->
      <nav class="sidebar">
        <div class="sidebar-logo gradient-text">⚡ AutoApply AI</div>

        <a routerLink="/dashboard" class="nav-item active" id="nav-dashboard">
          <span class="nav-icon">📊</span> Dashboard
        </a>
        <a routerLink="/jobs" class="nav-item" id="nav-jobs">
          <span class="nav-icon">💼</span> Job Matches
        </a>
        <a routerLink="/resume" class="nav-item" id="nav-resume">
          <span class="nav-icon">📄</span> Resume
        </a>
        <a routerLink="/applications" class="nav-item" id="nav-applications">
          <span class="nav-icon">📋</span> Applications
        </a>
        <a routerLink="/connect-platforms" class="nav-item">
          <span class="nav-icon">🔌</span> Connect Platforms
        </a>
        <a routerLink="/job-preferences" class="nav-item">
          <span class="nav-icon">⚙️</span> Search Preferences
        </a>
        <a routerLink="/profile" class="nav-item" id="nav-profile">
          <span class="nav-icon">👤</span> Profile
        </a>

        <div class="sidebar-bottom">
          <button class="nav-item logout-btn" (click)="logout()" id="logout-btn">
            <span class="nav-icon">🚪</span> Logout
          </button>
        </div>
      </nav>

      <!-- Main Content -->
      <main class="main-content" style="margin-left: 260px;">
        <div class="page-header">
          <div>
            <h1>Welcome back, {{ (user()?.name?.split(' ') ?? [])[0] || 'there' }} 👋</h1>
            <p class="text-secondary">Here's your job search automation overview</p>
          </div>
          <div class="header-actions">
            @if (!user()?.resumeUrl) {
              <a routerLink="/resume" class="btn btn-primary">
                📄 Upload Resume First
              </a>
            } @else {
              <a routerLink="/jobs" class="btn btn-primary" id="find-jobs-btn">
                🔍 Find Matching Jobs
              </a>
            }
          </div>
        </div>

        @if (!user()?.resumeUrl) {
          <!-- Onboarding Banner -->
          <div class="onboarding-banner glass-card">
            <div class="onboarding-icon">🚀</div>
            <div>
              <h3>Complete Your Profile to Start!</h3>
              <p>Upload your resume to unlock AI job matching and auto-apply features.</p>
            </div>
            <a routerLink="/resume" class="btn btn-primary">Upload Resume →</a>
          </div>
        }

        @if (isLoading()) {
          <div class="loading-state">
            <div class="spinner"></div>
            <p>Loading your dashboard...</p>
          </div>
        }

        @if (stats() && !isLoading()) {
          <!-- Stats Grid -->
          <div class="stats-grid animate-fade-in">
            <div class="stat-card glass-card">
              <div class="stat-icon">📋</div>
              <div class="stat-value">{{ stats()!.totalApplications }}</div>
              <div class="stat-label">Total Applications</div>
            </div>
            <div class="stat-card glass-card">
              <div class="stat-icon">✅</div>
              <div class="stat-value applied">{{ stats()!.appliedApplications }}</div>
              <div class="stat-label">Applied</div>
            </div>
            <div class="stat-card glass-card">
              <div class="stat-icon">📞</div>
              <div class="stat-value interview">{{ stats()!.interviewApplications }}</div>
              <div class="stat-label">Interviews</div>
            </div>
            <div class="stat-card glass-card">
              <div class="stat-icon">🎯</div>
              <div class="stat-value score">{{ stats()!.averageMatchScore }}%</div>
              <div class="stat-label">Avg Match Score</div>
            </div>
            <div class="stat-card glass-card">
              <div class="stat-icon">🏆</div>
              <div class="stat-value offer">{{ stats()!.offersReceived }}</div>
              <div class="stat-label">Offers Received</div>
            </div>
            <div class="stat-card glass-card">
              <div class="stat-icon">💼</div>
              <div class="stat-value">{{ stats()!.totalJobsAvailable }}</div>
              <div class="stat-label">Jobs Available</div>
            </div>
          </div>

          <!-- Application Status Overview -->
          <div class="dashboard-grid">
            <!-- Status Breakdown -->
            <div class="status-card glass-card">
              <h3 class="card-title">Application Pipeline</h3>
              <div class="pipeline">
                <div class="pipeline-step">
                  <span class="p-label">Pending</span>
                  <div class="p-bar">
                    <div class="p-fill pending" [style.width.%]="getPercent(stats()!.pendingApplications, stats()!.totalApplications)"></div>
                  </div>
                  <span class="p-count badge badge-pending">{{ stats()!.pendingApplications }}</span>
                </div>
                <div class="pipeline-step">
                  <span class="p-label">Applied</span>
                  <div class="p-bar">
                    <div class="p-fill applied" [style.width.%]="getPercent(stats()!.appliedApplications, stats()!.totalApplications)"></div>
                  </div>
                  <span class="p-count badge badge-applied">{{ stats()!.appliedApplications }}</span>
                </div>
                <div class="pipeline-step">
                  <span class="p-label">Interview</span>
                  <div class="p-bar">
                    <div class="p-fill interview" [style.width.%]="getPercent(stats()!.interviewApplications, stats()!.totalApplications)"></div>
                  </div>
                  <span class="p-count badge badge-interview">{{ stats()!.interviewApplications }}</span>
                </div>
                <div class="pipeline-step">
                  <span class="p-label">Rejected</span>
                  <div class="p-bar">
                    <div class="p-fill rejected" [style.width.%]="getPercent(stats()!.rejectedApplications, stats()!.totalApplications)"></div>
                  </div>
                  <span class="p-count badge badge-rejected">{{ stats()!.rejectedApplications }}</span>
                </div>
                <div class="pipeline-step">
                  <span class="p-label">Offers 🎉</span>
                  <div class="p-bar">
                    <div class="p-fill offer" [style.width.%]="getPercent(stats()!.offersReceived, stats()!.totalApplications)"></div>
                  </div>
                  <span class="p-count badge badge-offer">{{ stats()!.offersReceived }}</span>
                </div>
              </div>
            </div>

            <!-- Recent Applications -->
            <div class="recent-card glass-card">
              <div class="d-flex justify-between align-center mb-3">
                <h3 class="card-title">Recent Applications</h3>
                <a routerLink="/applications" class="btn btn-secondary btn-sm">View All</a>
              </div>

              @if (stats()!.recentApplications.length === 0) {
                <div class="empty-state">
                  <p>No applications yet. <a routerLink="/jobs">Find matching jobs →</a></p>
                </div>
              } @else {
                <div class="recent-list">
                  @for (app of stats()!.recentApplications; track app.id) {
                    <div class="recent-item">
                      <div class="recent-info">
                        <strong>{{ app.jobTitle }}</strong>
                        <span>{{ app.company }}</span>
                      </div>
                      <div class="recent-meta">
                        <div class="score-badge" [class]="getScoreClass(app.matchScore)">
                          {{ app.matchScore }}%
                        </div>
                        <span [class]="'badge badge-' + app.status.toLowerCase()">
                          {{ app.status }}
                        </span>
                      </div>
                    </div>
                  }
                </div>
              }
            </div>
          </div>

          <!-- Quick Actions -->
          <div class="quick-actions glass-card">
            <h3 class="card-title">Quick Actions</h3>
            <div class="actions-grid">
              <a routerLink="/jobs" class="action-btn">
                <span class="action-icon">🔍</span>
                <span>Browse Jobs</span>
              </a>
              <a routerLink="/jobs" [queryParams]="{tab: 'matching'}" class="action-btn">
                <span class="action-icon">🎯</span>
                <span>AI Matches</span>
              </a>
              <a routerLink="/resume" class="action-btn">
                <span class="action-icon">📄</span>
                <span>Update Resume</span>
              </a>
              <a routerLink="/applications" class="action-btn">
                <span class="action-icon">📊</span>
                <span>Track Applications</span>
              </a>
            </div>
          </div>
        }
      </main>
    </div>
  `,
  styles: [`
    .page-header {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      margin-bottom: 32px;
    }
    .page-header h1 { font-size: 28px; margin-bottom: 4px; }
    .text-secondary { color: #A0A3C4; }

    .onboarding-banner {
      display: flex;
      align-items: center;
      gap: 20px;
      padding: 24px 28px;
      margin-bottom: 32px;
      background: rgba(108, 99, 255, 0.08);
      border-color: rgba(108, 99, 255, 0.3);
    }
    .onboarding-icon { font-size: 36px; }
    .onboarding-banner h3 { margin-bottom: 4px; }
    .onboarding-banner p { color: #A0A3C4; font-size: 14px; }

    .loading-state {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 16px;
      padding: 60px;
      color: #A0A3C4;
    }

    .stats-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
      gap: 16px;
      margin-bottom: 24px;
    }

    .stat-card {
      padding: 24px;
      text-align: center;
    }

    .stat-icon { font-size: 28px; margin-bottom: 12px; }
    .stat-value { font-size: 36px; font-weight: 800; font-family: 'Space Grotesk', sans-serif; }
    .stat-value.applied { color: #60B3FF; }
    .stat-value.interview { color: #8B85FF; }
    .stat-value.offer { color: #00D4AA; }
    .stat-value.score { color: #FFB800; }
    .stat-label { color: #A0A3C4; font-size: 12px; font-weight: 600; text-transform: uppercase; margin-top: 4px; }

    .dashboard-grid {
      display: grid;
      grid-template-columns: 1fr 1.4fr;
      gap: 24px;
      margin-bottom: 24px;
    }

    .status-card, .recent-card {
      padding: 28px;
    }

    .card-title { font-size: 18px; margin-bottom: 20px; }

    .pipeline { display: flex; flex-direction: column; gap: 16px; }
    .pipeline-step { display: flex; align-items: center; gap: 12px; }
    .p-label { width: 80px; font-size: 13px; color: #A0A3C4; }
    .p-bar { flex: 1; height: 8px; background: rgba(255,255,255,0.05); border-radius: 4px; overflow: hidden; }
    .p-fill { height: 100%; border-radius: 4px; transition: width 0.8s ease; min-width: 4px; }
    .p-fill.pending { background: #FFB800; }
    .p-fill.applied { background: #60B3FF; }
    .p-fill.interview { background: #8B85FF; }
    .p-fill.rejected { background: #FF6B6B; }
    .p-fill.offer { background: #00D4AA; }
    .p-count { min-width: 60px; text-align: right; }

    .recent-list { display: flex; flex-direction: column; gap: 12px; }
    .recent-item {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 14px;
      background: rgba(255,255,255,0.03);
      border-radius: 10px;
    }
    .recent-info strong { display: block; font-size: 14px; margin-bottom: 2px; }
    .recent-info span { color: #A0A3C4; font-size: 13px; }
    .recent-meta { display: flex; align-items: center; gap: 10px; }
    .score-badge {
      font-size: 12px;
      font-weight: 700;
      padding: 3px 10px;
      border-radius: 20px;
    }
    .score-badge.high { background: rgba(0,212,170,0.15); color: #00D4AA; }
    .score-badge.medium { background: rgba(255,184,0,0.15); color: #FFB800; }
    .score-badge.low { background: rgba(255,107,107,0.15); color: #FF6B6B; }

    .empty-state { text-align: center; padding: 40px 20px; color: #A0A3C4; }

    .quick-actions { padding: 28px; }
    .actions-grid {
      display: grid;
      grid-template-columns: repeat(4, 1fr);
      gap: 16px;
      margin-top: 8px;
    }

    .action-btn {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 8px;
      padding: 20px 16px;
      background: rgba(255,255,255,0.03);
      border-radius: 12px;
      text-decoration: none;
      color: #C0C3E0;
      font-size: 13px;
      font-weight: 600;
      transition: all 0.2s;
    }
    .action-btn:hover {
      background: rgba(108,99,255,0.1);
      color: #8B85FF;
      transform: translateY(-2px);
    }
    .action-icon { font-size: 28px; }

    .sidebar-bottom { margin-top: auto; }
    .logout-btn { width: 100%; border: none; background: none; cursor: pointer; color: #A0A3C4; }
    .logout-btn:hover { background: rgba(255,107,107,0.1); color: #FF6B6B; }

    @media (max-width: 1024px) {
      .dashboard-grid { grid-template-columns: 1fr; }
      .actions-grid { grid-template-columns: repeat(2, 1fr); }
    }
  `]
})
export class DashboardComponent implements OnInit {
  private userService = inject(UserService);
  private authService = inject(AuthService);

  user = this.authService.currentUser;
  stats = signal<DashboardStats | null>(null);
  isLoading = signal(true);

  ngOnInit() {
    this.userService.getDashboardStats().subscribe({
      next: (data) => {
        this.stats.set(data);
        this.isLoading.set(false);
      },
      error: () => this.isLoading.set(false)
    });
  }

  getPercent(part: number, total: number): number {
    return total > 0 ? Math.round((part / total) * 100) : 0;
  }

  getScoreClass(score: number): string {
    if (score >= 80) return 'high';
    if (score >= 60) return 'medium';
    return 'low';
  }

  logout() {
    this.authService.logout();
  }
}
