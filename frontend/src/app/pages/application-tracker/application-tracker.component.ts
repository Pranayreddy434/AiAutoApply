import { Component, OnInit, ChangeDetectionStrategy, signal, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { ApplicationService } from '../../services/application.service';
import { AuthService } from '../../services/auth.service';
import { Application, PageResponse } from '../../models/models';

@Component({
  selector: 'app-application-tracker',
  standalone: true,
  imports: [CommonModule, RouterLink, FormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="page-wrapper">
      <nav class="sidebar">
        <div class="sidebar-logo gradient-text">⚡ AutoApply AI</div>
        <a routerLink="/dashboard" class="nav-item" id="nav-dashboard"><span class="nav-icon">📊</span> Dashboard</a>
        <a routerLink="/jobs" class="nav-item" id="nav-jobs"><span class="nav-icon">💼</span> Job Matches</a>
        <a routerLink="/resume" class="nav-item" id="nav-resume"><span class="nav-icon">📄</span> Resume</a>
        <a routerLink="/applications" class="nav-item active" id="nav-applications"><span class="nav-icon">📋</span> Applications</a>
        <a routerLink="/connect-platforms" class="nav-item"><span class="nav-icon">🔌</span> Connect Platforms</a>
        <a routerLink="/job-preferences" class="nav-item"><span class="nav-icon">⚙️</span> Search Preferences</a>
        <a routerLink="/profile" class="nav-item" id="nav-profile"><span class="nav-icon">👤</span> Profile</a>
        <div class="sidebar-bottom">
          <button class="nav-item logout-btn" (click)="logout()"><span class="nav-icon">🚪</span> Logout</button>
        </div>
      </nav>

      <main class="main-content" style="margin-left: 260px;">
        <div class="page-header">
          <div>
            <h1>Application Tracker</h1>
            <p style="color:#A0A3C4">Track all your job applications in one place</p>
          </div>
          <a routerLink="/jobs" class="btn btn-primary btn-sm" id="apply-more-btn">+ Apply to More Jobs</a>
        </div>

        <!-- Status Filter Tabs -->
        <div class="filter-tabs glass-card">
          @for (tab of statusTabs; track tab.value) {
            <button
              class="filter-tab"
              [class.active]="activeFilter() === tab.value"
              [id]="'filter-' + tab.value.toLowerCase()"
              (click)="setFilter(tab.value)">
              {{ tab.label }}
              @if (tab.count !== null) {
                <span class="tab-count">{{ tab.count }}</span>
              }
            </button>
          }
        </div>

        @if (isLoading()) {
          <div class="loading-container">
            <div class="spinner"></div>
            <p>Loading applications...</p>
          </div>
        }

        @if (!isLoading()) {
          <!-- Applications Table -->
          <div class="table-wrapper glass-card animate-fade-in">
            @if (applications().length === 0) {
              <div class="empty-state-full">
                <div class="empty-icon">📋</div>
                <h3>No Applications Yet</h3>
                <p>Start applying to jobs to see them here</p>
                <a routerLink="/jobs" class="btn btn-primary">Find Matching Jobs →</a>
              </div>
            } @else {
              <table class="applications-table">
                <thead>
                  <tr>
                    <th>Job Title & Company</th>
                    <th>Match Score</th>
                    <th>Status</th>
                    <th>Applied Date</th>
                    <th>Auto-Applied</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  @for (app of applications(); track app.id) {
                    <tr class="app-row" [id]="'app-row-' + app.id">
                      <td class="job-cell">
                        <div class="job-company-logo">{{ app.company.charAt(0) }}</div>
                        <div>
                          <strong>{{ app.jobTitle }}</strong>
                          <span class="company-label">{{ app.company }}</span>
                        </div>
                      </td>
                      <td>
                        <div class="score-pill" [class]="getScoreClass(app.matchScore)">
                          🎯 {{ app.matchScore | number:'1.0-0' }}%
                        </div>
                      </td>
                      <td>
                        <span [class]="'badge badge-' + app.status.toLowerCase()">
                          {{ getStatusIcon(app.status) }} {{ app.status }}
                        </span>
                      </td>
                      <td class="date-cell">
                        {{ app.appliedDate ? (app.appliedDate | date:'MMM d, y') : '—' }}
                      </td>
                      <td>
                        <span [class]="app.autoApplied ? 'auto-badge yes' : 'auto-badge no'">
                          {{ app.autoApplied ? '🤖 Bot' : '👤 Manual' }}
                        </span>
                      </td>
                      <td class="actions-cell">
                        <!-- Status update dropdown -->
                        <select
                          [id]="'status-select-' + app.id"
                          (change)="updateStatus(app, $event)"
                          class="status-select">
                          <option *ngFor="let s of statusOptions" [value]="s" [selected]="s === app.status">{{ s }}</option>
                        </select>
                        <a [href]="app.jobUrl" target="_blank" class="action-link" title="View Job">↗</a>
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            }
          </div>

          <!-- Pagination -->
          @if (totalPages() > 1) {
            <div class="pagination">
              <button class="btn btn-secondary btn-sm" [disabled]="currentPage() === 0" (click)="prevPage()">← Prev</button>
              <span class="page-info">{{ currentPage() + 1 }} / {{ totalPages() }}</span>
              <button class="btn btn-secondary btn-sm" [disabled]="currentPage() === totalPages() - 1" (click)="nextPage()">Next →</button>
            </div>
          }
        }
      </main>
    </div>
  `,
  styles: [`
    .page-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 24px;
    }
    .page-header h1 { font-size: 28px; margin-bottom: 4px; }

    .filter-tabs {
      display: flex;
      gap: 4px;
      padding: 8px;
      margin-bottom: 24px;
      overflow-x: auto;
    }

    .filter-tab {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 10px 18px;
      border: none;
      border-radius: 8px;
      background: transparent;
      color: #A0A3C4;
      font-size: 13px;
      font-weight: 600;
      cursor: pointer;
      white-space: nowrap;
      transition: all 0.2s;
    }

    .filter-tab.active {
      background: rgba(108, 99, 255, 0.15);
      color: #8B85FF;
    }

    .tab-count {
      background: rgba(255,255,255,0.1);
      padding: 2px 8px;
      border-radius: 10px;
      font-size: 11px;
    }

    .loading-container {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 12px;
      padding: 80px;
      color: #A0A3C4;
    }

    .table-wrapper { overflow: hidden; }

    .applications-table {
      width: 100%;
      border-collapse: collapse;
    }

    .applications-table thead tr {
      border-bottom: 1px solid rgba(255,255,255,0.06);
    }

    .applications-table th {
      padding: 16px 20px;
      text-align: left;
      font-size: 12px;
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.5px;
      color: #A0A3C4;
    }

    .app-row {
      border-bottom: 1px solid rgba(255,255,255,0.04);
      transition: background 0.2s;
    }

    .app-row:hover { background: rgba(255,255,255,0.02); }

    .applications-table td {
      padding: 16px 20px;
      vertical-align: middle;
    }

    .job-cell {
      display: flex !important;
      align-items: center;
      gap: 12px;
    }

    .job-company-logo {
      width: 36px;
      height: 36px;
      border-radius: 8px;
      background: linear-gradient(135deg, #6C63FF, #00D4AA);
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 700;
      font-size: 14px;
      color: white;
      flex-shrink: 0;
    }

    .job-cell strong { display: block; font-size: 14px; margin-bottom: 2px; }
    .company-label { color: #A0A3C4; font-size: 13px; }

    .score-pill {
      display: inline-flex;
      padding: 4px 12px;
      border-radius: 20px;
      font-size: 13px;
      font-weight: 700;
    }

    .score-pill.high { background: rgba(0,212,170,0.12); color: #00D4AA; }
    .score-pill.medium { background: rgba(255,184,0,0.12); color: #FFB800; }
    .score-pill.low { background: rgba(255,107,107,0.12); color: #FF6B6B; }

    .date-cell { color: #A0A3C4; font-size: 13px; }

    .auto-badge {
      padding: 4px 10px;
      border-radius: 20px;
      font-size: 12px;
      font-weight: 600;
    }
    .auto-badge.yes { background: rgba(108,99,255,0.12); color: #8B85FF; }
    .auto-badge.no { background: rgba(255,255,255,0.05); color: #A0A3C4; }

    .actions-cell { display: flex; align-items: center; gap: 10px; }

    .status-select {
      background: rgba(255,255,255,0.05);
      border: 1px solid rgba(255,255,255,0.1);
      border-radius: 6px;
      color: #C0C3E0;
      padding: 6px 10px;
      font-size: 12px;
      cursor: pointer;
      outline: none;
    }

    .action-link {
      padding: 6px 10px;
      background: rgba(255,255,255,0.05);
      border-radius: 6px;
      color: #A0A3C4;
      text-decoration: none;
      font-size: 14px;
      transition: all 0.2s;
    }
    .action-link:hover { background: rgba(108,99,255,0.15); color: #8B85FF; }

    .empty-state-full {
      text-align: center;
      padding: 80px;
      color: #A0A3C4;
    }

    .empty-icon { font-size: 64px; margin-bottom: 20px; }
    .empty-state-full h3 { font-size: 24px; margin-bottom: 8px; color: #F0F0FF; }
    .empty-state-full p { margin-bottom: 24px; }

    .pagination {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 16px;
      padding: 24px;
    }
    .page-info { color: #A0A3C4; font-size: 14px; }

    .sidebar-bottom { margin-top: auto; }
    .logout-btn { width: 100%; border: none; background: none; cursor: pointer; color: #A0A3C4; }
    .logout-btn:hover { background: rgba(255,107,107,0.1); color: #FF6B6B; }
  `]
})
export class ApplicationTrackerComponent implements OnInit {
  private appService = inject(ApplicationService);
  private authService = inject(AuthService);

  applications = signal<Application[]>([]);
  isLoading = signal(true);
  activeFilter = signal('');
  currentPage = signal(0);
  totalPages = signal(0);
  totalElements = signal(0);

  statusTabs = [
    { label: 'All', value: '', count: null as number | null },
    { label: '⏳ Pending', value: 'PENDING', count: null as number | null },
    { label: '✅ Applied', value: 'APPLIED', count: null as number | null },
    { label: '📞 Interview', value: 'INTERVIEW', count: null as number | null },
    { label: '🎉 Offer', value: 'OFFER', count: null as number | null },
    { label: '❌ Rejected', value: 'REJECTED', count: null as number | null },
  ];

  statusOptions = ['PENDING', 'APPLIED', 'INTERVIEW', 'OFFER', 'REJECTED', 'WITHDRAWN'];

  ngOnInit() {
    this.loadApplications();
  }

  loadApplications() {
    this.isLoading.set(true);
    this.appService.getApplications(this.currentPage(), 20, this.activeFilter() || undefined).subscribe({
      next: (page) => {
        this.applications.set(page.content);
        this.totalElements.set(page.totalElements);
        this.totalPages.set(page.totalPages);
        this.updateTabCounts();
        this.isLoading.set(false);
      },
      error: () => this.isLoading.set(false)
    });
  }

  updateTabCounts() {
    if (this.activeFilter() === '') {
      this.statusTabs[0].count = this.totalElements();
    }
  }

  setFilter(value: string) {
    this.activeFilter.set(value);
    this.currentPage.set(0);
    this.loadApplications();
  }

  updateStatus(app: Application, event: Event) {
    const status = (event.target as HTMLSelectElement).value;
    this.appService.updateStatus(app.id, status).subscribe({
      next: (updated) => {
        this.applications.update(list => list.map(a => a.id === updated.id ? updated : a));
      }
    });
  }

  prevPage() { this.currentPage.update(p => p - 1); this.loadApplications(); }
  nextPage() { this.currentPage.update(p => p + 1); this.loadApplications(); }

  getScoreClass(score: number): string {
    if (score >= 80) return 'high';
    if (score >= 60) return 'medium';
    return 'low';
  }

  getStatusIcon(status: string): string {
    const icons: Record<string, string> = {
      'PENDING': '⏳', 'APPLIED': '✅', 'INTERVIEW': '📞',
      'OFFER': '🎉', 'REJECTED': '❌', 'WITHDRAWN': '↩️'
    };
    return icons[status] || '';
  }

  logout() { this.authService.logout(); }
}
