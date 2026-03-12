import { Component, OnInit, signal, inject, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { JobService } from '../../services/job.service';
import { ApplicationService } from '../../services/application.service';
import { AuthService } from '../../services/auth.service';
import { UserService } from '../../services/user.service';
import { AutoApplyQuestion, AutoApplyResponse, Job, Application } from '../../models/models';

@Component({
  selector: 'app-job-list',
  standalone: true,
  imports: [CommonModule, RouterLink, FormsModule],
  template: `
    <!-- ═══════════════════════════════════════════════════════════════════ -->
    <!-- Naukri Auto-Apply Modal                                            -->
    <!-- ═══════════════════════════════════════════════════════════════════ -->
    @if (showNaukriModal()) {
      <div class="modal-backdrop" (click)="!isAutoApplying() && closeModal()">
        <div class="naukri-modal glass-card" (click)="$event.stopPropagation()">

          <!-- Header -->
          <div class="modal-header">
            <div class="naukri-modal-brand">
              <div class="naukri-logo-modal" [style.background]="modalJob()?.source === 'LINKEDIN' ? 'linear-gradient(135deg, #0A66C2, #408FFB)' : modalJob()?.source === 'INDEED' ? 'linear-gradient(135deg, #2164f4, #5a8efb)' : ''">
                {{ modalJob()?.source === 'LINKEDIN' ? 'in' : modalJob()?.source === 'INDEED' ? 'I' : 'N' }}
              </div>
              <div>
                <h2 style="margin:0;font-size:20px">Auto Apply on {{ getModalSourceName() }}</h2>
                <p style="color:#A0A3C4;font-size:13px;margin:2px 0 0">
                  {{ modalJob()?.title }} · {{ modalJob()?.company }}
                </p>
              </div>
            </div>
            @if (!isAutoApplying()) {
              <button class="close-btn" (click)="closeModal()" id="close-naukri-modal">✕</button>
            }
          </div>

          <!-- ── INITIAL STATE ─────────────────────────────────── -->
          @if (!isAutoApplying() && !autoApplyResult()) {
            <div class="automation-info">
              <div class="info-icon">🤖</div>
              <div>
                <strong>Fully Automated Apply</strong>
                <p style="color:#A0A3C4;font-size:13px;margin:4px 0 0">
                  Our bot opens {{ getModalSourceName() }}, logs in with your saved credentials
                  (<strong>{{ getSourceEmail(modalJob()?.source) }}</strong>), and clicks Apply — automatically. No manual steps!
                </p>
              </div>
            </div>
            <button
              class="btn btn-naukri btn-launch w-full"
              [style.background]="modalJob()?.source === 'LINKEDIN' ? 'linear-gradient(135deg, #0A66C2, #408FFB)' : modalJob()?.source === 'INDEED' ? 'linear-gradient(135deg, #2164f4, #5a8efb)' : ''"
              (click)="startAutoApply()">
              ⚡ Start Auto Apply on {{ getModalSourceName() }}
            </button>
          }

          <!-- ── IN PROGRESS ────────────────────────────────────── -->
          @if (isAutoApplying()) {
            <div class="auto-apply-progress">
              <div class="progress-steps">
                @for (step of autoApplySteps; track step.label; let i = $index) {
                  <div class="progress-step"
                    [class.step-active]="autoApplyStepIndex() === i"
                    [class.step-done]="autoApplyStepIndex() > i">
                    <div class="progress-icon">
                      @if (autoApplyStepIndex() > i) { ✅ }
                      @else if (autoApplyStepIndex() === i) {
                        <span class="spinner-sm"></span>
                      }
                      @else { {{ step.icon }} }
                    </div>
                    <div class="progress-label">{{ step.label }}</div>
                  </div>
                }
              </div>
              <p style="color:#A0A3C4;text-align:center;font-size:13px;margin-top:16px">
                {{ autoApplyStatus() }}
              </p>
              <p style="color:#5A5D7A;text-align:center;font-size:12px;margin-top:4px">
                This takes about 20-30 seconds...
              </p>
            </div>
          }

          <!-- ── RESULT: SUCCESS ─────────────────────────────────── -->
          @if (!isAutoApplying() && autoApplyResult()?.status === 'SUCCESS') {
            <div class="result-box result-success">
              <div class="result-icon">🎉</div>
              <h3>Applied Successfully!</h3>
              <p>{{ autoApplyResult()?.message }}</p>
            </div>
            <button class="btn btn-primary w-full" style="margin-top:16px" (click)="closeModal()">Done ✓</button>
          }

          <!-- ── RESULT: ALREADY APPLIED / EXPIRED ───────────────── -->
          @if (!isAutoApplying() && autoApplyResult()?.status === 'ALREADY_APPLIED_OR_EXPIRED') {
            <div class="result-box result-warn">
              <div class="result-icon">ℹ️</div>
              <h3>Already Applied or Job Expired</h3>
              <p>{{ autoApplyResult()?.message }}</p>
            </div>
            <a [href]="getManualJobUrl()" target="_blank" rel="noopener"
               class="btn btn-naukri w-full" style="margin-top:16px;display:flex;justify-content:center;text-decoration:none">
              Open Job on {{ getModalSourceName() }} ↗
            </a>
          }

          <!-- ── RESULT: LOGIN FAILED ────────────────────────────── -->
          @if (!isAutoApplying() && autoApplyResult()?.status === 'LOGIN_FAILED') {
            <div class="result-box result-error">
              <div class="result-icon">❌</div>
              <h3>{{ getModalSourceName() }} Login Failed</h3>
              <p>{{ autoApplyResult()?.message }}</p>
              <p style="font-size:13px;margin-top:8px;color:#A0A3C4">
                Go to <a routerLink="/connect-platforms" style="color:#8B85FF">Connect Platforms</a> and update your credentials.
              </p>
            </div>
            <button class="btn btn-secondary w-full" style="margin-top:16px" (click)="closeModal()">Close</button>
          }

          
          <!-- ── RESULT: MANUAL APPLY REQUIRED ──────────────────────── -->
          @if (!isAutoApplying() && autoApplyResult()?.status === 'MANUAL_APPLY_REQUIRED') {
            <div class="result-box result-warn">
              <div class="result-icon">📋</div>
              <h3>First-Time Manual Apply</h3>
              <p>{{ autoApplyResult()?.message }}</p>
            </div>
            <a [href]="getManualJobUrl()" target="_blank" rel="noopener"
               class="btn btn-naukri w-full" style="margin-top:16px;display:flex;justify-content:center;text-decoration:none">
              Apply Manually on {{ getModalSourceName() }} ↗
            </a>
            <p style="font-size:12px;color:#A0A3C4;text-align:center;margin-top:10px">
              Once you finish this application manually, the system will learn from it!
            </p>
          }

          @if (!isAutoApplying() && autoApplyResult()?.status === 'ERROR') {
            <div class="result-box result-error">
              <div class="result-icon">⚠️</div>
              <h3>Auto-Apply Error</h3>
              <p>{{ autoApplyResult()?.message }}</p>
            </div>
            <a [href]="getManualJobUrl()" target="_blank" rel="noopener"
               class="btn btn-naukri w-full" style="margin-top:16px;display:flex;justify-content:center;text-decoration:none">
              Apply Manually on {{ getModalSourceName() }} ↗
            </a>
          }

        </div>
      </div>
    }

    <!-- Approval Modal (New jobs found) -->
    @if (pendingApprovalJob()) {
      <div class="modal-backdrop" (click)="closeApprovalModal()">
        <div class="naukri-modal glass-card animate-slide-up" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <div class="naukri-modal-brand">
              <div class="naukri-logo-modal" [style.background]="getBrandGradient(pendingApprovalJob()?.source)">
                {{ getBrandIcon(pendingApprovalJob()?.source) }}
              </div>
              <div>
                <h2 style="margin:0;font-size:18px">New Job Match Found!</h2>
                <p style="color:#A0A3C4;font-size:13px;margin:2px 0 0">Should we auto-apply for you?</p>
              </div>
            </div>
            <button class="close-btn" (click)="closeApprovalModal()">✕</button>
          </div>

          <div class="job-preview glass-card" style="margin-bottom:20px; padding:16px; background:rgba(255,255,255,0.03)">
            <h3 style="margin:0 0 4px; font-size:16px">{{ pendingApprovalJob()?.jobTitle }}</h3>
            <p style="margin:0 0 10px; color:#8B85FF; font-weight:600">{{ pendingApprovalJob()?.company }}</p>
            <div style="display:flex; gap:8px; flex-wrap:wrap">
              <span class="meta-chip">🎯 {{ pendingApprovalJob()?.matchScore }}% Match</span>
              <span class="meta-chip">🚀 {{ pendingApprovalJob()?.source || 'Job Board' }}</span>
            </div>
          </div>

          <div style="display:grid; grid-template-columns:1fr 1fr; gap:12px">
            <button class="btn btn-secondary w-full" (click)="rejectApplication(pendingApprovalJob()!)">
              Skip This
            </button>
            <button class="btn btn-primary w-full" (click)="approveApplication(pendingApprovalJob()!)">
              ⚡ Yes, Apply Now
            </button>
          </div>
        </div>
      </div>
    }

    <div class="page-wrapper">
      <nav class="sidebar">
        <div class="sidebar-logo gradient-text">⚡ AutoApply AI</div>
        @if (currentUser) {
          <a routerLink="/dashboard" class="nav-item" id="nav-dashboard"><span class="nav-icon">📊</span> Dashboard</a>
          <a routerLink="/jobs"      class="nav-item active" id="nav-jobs"><span class="nav-icon">💼</span> Job Matches</a>
          <a routerLink="/resume"    class="nav-item" id="nav-resume"><span class="nav-icon">📄</span> Resume</a>
          <a routerLink="/applications" class="nav-item" id="nav-applications"><span class="nav-icon">📋</span> Applications</a>
          <a routerLink="/connect-platforms" class="nav-item"><span class="nav-icon">🔌</span> Connect Platforms</a>
          <a routerLink="/job-preferences" class="nav-item"><span class="nav-icon">⚙️</span> Search Preferences</a>
          <a routerLink="/profile"   class="nav-item" id="nav-profile"><span class="nav-icon">👤</span> Profile</a>
          <div class="sidebar-bottom">
            <button class="nav-item logout-btn" (click)="logout()">
              <span class="nav-icon">🚪</span> Logout
            </button>
          </div>
        } @else {
          <a routerLink="/" class="nav-item"><span class="nav-icon">🏠</span> Home</a>
          <a routerLink="/jobs" class="nav-item active"><span class="nav-icon">💼</span> Browse Jobs</a>
          <div class="sidebar-bottom" style="padding: 20px; display: flex; flex-direction: column; gap: 10px;">
            <a routerLink="/login" class="btn btn-secondary btn-sm" style="text-align: center;">Login</a>
            <a routerLink="/signup" class="btn btn-primary btn-sm" style="text-align: center;">Sign Up</a>
          </div>
        }
      </nav>

      <main class="main-content" style="margin-left:260px;">
        <div class="page-header">
          <div>
            <h1>Job Matches</h1>
            <p style="color:#A0A3C4">AI-matched jobs based on your resume skills</p>
          </div>
        </div>

        @if (autoApplyNotice()) {
          <div
            class="auto-apply-banner glass-card"
            [class.success]="autoApplyNotice()!.type === 'success'"
            [class.error]="autoApplyNotice()!.type === 'error'"
            [class.info]="autoApplyNotice()!.type === 'info'">
            {{ autoApplyNotice()!.message }}
          </div>
        }

        <!-- Connection Banners -->
        @if (hasSourceJobs('NAUKRI') && !isSourceConnected('NAUKRI')) {
          <div class="naukri-banner glass-card">
            <div class="naukri-logo-sm" style="background:linear-gradient(135deg,#FF4040,#FF6B6B)">N</div>
            <div style="flex:1">
              <strong style="color:#FF6B6B">Connect your Naukri account to auto-apply!</strong>
              <p style="color:#A0A3C4;font-size:13px;margin:2px 0 0">
                {{ sourceJobCount('NAUKRI') }} Naukri jobs found. Save your credentials once → the bot applies for you automatically.
              </p>
            </div>
            <a routerLink="/connect-platforms" class="btn btn-naukri btn-sm">🔴 Connect Naukri →</a>
          </div>
        }
        @if (hasSourceJobs('LINKEDIN') && !isSourceConnected('LINKEDIN')) {
          <div class="naukri-banner glass-card">
            <div class="naukri-logo-sm" style="background:linear-gradient(135deg,#0A66C2,#408FFB)">in</div>
            <div style="flex:1">
              <strong style="color:#408FFB">Connect your LinkedIn account to auto-apply!</strong>
              <p style="color:#A0A3C4;font-size:13px;margin:2px 0 0">
                {{ sourceJobCount('LINKEDIN') }} LinkedIn jobs found. Save your credentials once → the bot applies for you automatically.
              </p>
            </div>
            <a routerLink="/connect-platforms" class="btn btn-naukri btn-sm" style="background:linear-gradient(135deg,#0A66C2,#408FFB)">🔗 Connect LinkedIn →</a>
          </div>
        }
        @if (hasSourceJobs('INDEED') && !isSourceConnected('INDEED')) {
          <div class="naukri-banner glass-card">
            <div class="naukri-logo-sm" style="background:linear-gradient(135deg,#2164f4,#5a8efb)">I</div>
            <div style="flex:1">
              <strong style="color:#5a8efb">Connect your Indeed account to auto-apply!</strong>
              <p style="color:#A0A3C4;font-size:13px;margin:2px 0 0">
                {{ sourceJobCount('INDEED') }} Indeed jobs found. Save your credentials once → the bot applies for you automatically.
              </p>
            </div>
            <a routerLink="/connect-platforms" class="btn btn-naukri btn-sm" style="background:linear-gradient(135deg,#2164f4,#5a8efb)">🚀 Connect Indeed →</a>
          </div>
        }

        <!-- Filter Bar -->
        <div class="filter-bar glass-card">
          <div class="search-box">
            <span class="search-icon">🔍</span>
            <input type="text" id="job-search"
              [(ngModel)]="searchKeyword"
              (ngModelChange)="onSearch()"
              placeholder="Search by title, skill, company..."
              class="search-input">
          </div>
          <select class="filter-select" [ngModel]="daysFilter()" (ngModelChange)="setDaysFilter($event)">
            <option [ngValue]="1">Last 24 hours</option>
            <option [ngValue]="3">Last 3 days</option>
            <option [ngValue]="7">Last 7 days</option>
            <option [ngValue]="14">Last 14 days</option>
            <option [ngValue]="30">Last 30 days</option>
            <option [ngValue]="null">All time</option>
          </select>
          <div class="tab-buttons">
            <button class="tab-btn" [class.active]="activeTab() === 'all'"
              (click)="setTab('all')" id="tab-all">
              All Jobs ({{ totalElements() }})
            </button>
            <button class="tab-btn" [class.active]="activeTab() === 'matching'"
              (click)="setTab('matching')" id="tab-matching">
              🎯 AI Matches
            </button>
            @if (hasSourceJobs('NAUKRI') || isSourceConnected('NAUKRI')) {
              <button class="tab-btn tab-btn-naukri" [class.active]="activeTab() === 'naukri'" (click)="setTab('naukri')" id="tab-naukri">
                🔴 Naukri ({{ sourceJobCount('NAUKRI') }})
              </button>
            }
            @if (hasSourceJobs('LINKEDIN') || isSourceConnected('LINKEDIN')) {
              <button class="tab-btn tab-btn-linkedin" [class.active]="activeTab() === 'linkedin'" (click)="setTab('linkedin')" id="tab-linkedin">
                in Linked ({{ sourceJobCount('LINKEDIN') }})
              </button>
            }
            @if (hasSourceJobs('INDEED') || isSourceConnected('INDEED')) {
              <button class="tab-btn tab-btn-indeed" [class.active]="activeTab() === 'indeed'" (click)="setTab('indeed')" id="tab-indeed">
                🚀 Indeed ({{ sourceJobCount('INDEED') }})
              </button>
            }
            @if (hasSourceJobs('ADZUNA')) {
              <button class="tab-btn tab-btn-adzuna" [class.active]="activeTab() === 'adzuna'" (click)="setTab('adzuna')" id="tab-adzuna">
                🌐 Adzuna ({{ sourceJobCount('ADZUNA') }})
              </button>
            }
          </div>
        </div>

        <!-- Loading -->
        @if (isLoading()) {
          <div class="loading-container">
            <div class="spinner"></div>
            <p>Finding the best matches for you...</p>
          </div>
        }

        <!-- Job Cards -->
        @if (!isLoading()) {
          <div class="jobs-grid animate-fade-in">
            @for (job of jobs(); track job.id) {
              <div class="job-card glass-card"
                [class.applied]="job.isApplied"
                [class.naukri-card]="job.source === 'NAUKRI'">

                @if (job.source === 'NAUKRI') {
                  <div class="naukri-badge">
                    <span class="naukri-dot">N</span> Naukri
                  </div>
                }

                <div class="job-header">
                  <div class="company-info">
                    <div class="company-logo" [class.naukri-logo-icon]="job.source === 'NAUKRI'">
                      {{ job.company.charAt(0) }}
                    </div>
                    <div>
                      <h3 class="job-title">{{ job.title }}</h3>
                      <p class="company-name">{{ job.company }}</p>
                    </div>
                  </div>
                  @if (job.matchScore) {
                    <div class="match-score" [class]="getScoreClass(job.matchScore)">
                      <span class="score-value">{{ job.matchScore | number:'1.0-0' }}%</span>
                      <span class="score-label">Match</span>
                    </div>
                  }
                </div>

                <div class="job-meta">
                  <span class="meta-chip">📍 {{ job.location || 'Location N/A' }}</span>
                  <span class="meta-chip">💰 {{ job.salaryRange || 'Salary N/A' }}</span>
                  @if (job.isRemote) { <span class="meta-chip remote">🌐 Remote</span> }
                  <span class="meta-chip"
                    [class.source-naukri]="job.source === 'NAUKRI'"
                    [class.source]="job.source !== 'NAUKRI'">
                    {{ job.source }}
                  </span>
                </div>

                @if (job.requiredSkills) {
                  <div class="skills-section">
                    @for (skill of getTopSkills(job.requiredSkills); track skill) {
                      <span class="skill-tag">{{ skill }}</span>
                    }
                  </div>
                }

                <p class="job-description">{{ getExcerpt(job.description) }}</p>

                <div class="job-actions">
                  @if (currentUser) {
                    @if (job.isApplied) {
                      <button class="btn btn-secondary btn-sm" disabled>✓ Applied</button>
                    } @else if (job.source === 'NAUKRI' || job.source === 'LINKEDIN' || job.source === 'INDEED') {
                      @if (isSourceConnected(job.source)) {
                        <button
                          class="btn btn-naukri btn-sm"
                          [style.background]="job.source === 'LINKEDIN' ? 'linear-gradient(135deg, #0A66C2, #408FFB)' : job.source === 'INDEED' ? 'linear-gradient(135deg, #2164f4, #5a8efb)' : ''"
                          [id]="'auto-apply-' + job.id"
                          [disabled]="applyingJobId() === job.id"
                          (click)="openAutoApplyModal(job)">
                          @if (applyingJobId() === job.id) { <span class="spinner" style="width:14px;height:14px;border-width:2px"></span> }
                          ⚡ Auto Apply
                        </button>
                      } @else {
                        <a routerLink="/connect-platforms"
                          class="btn btn-naukri-outline btn-sm"
                          [style.color]="job.source === 'LINKEDIN' ? '#408FFB' : job.source === 'INDEED' ? '#5a8efb' : ''"
                          [style.borderColor]="job.source === 'LINKEDIN' ? 'rgba(64, 143, 251, 0.4)' : job.source === 'INDEED' ? 'rgba(90, 142, 251, 0.4)' : ''"
                          [id]="'connect-to-apply-' + job.id">
                          Connect {{ job.source === 'LINKEDIN' ? 'LinkedIn' : job.source === 'INDEED' ? 'Indeed' : 'Naukri' }} to Apply
                        </a>
                      }
                    } @else {
                      <button class="btn btn-primary btn-sm"
                        [id]="'apply-' + job.id"
                        [disabled]="applyingJobId() === job.id"
                        (click)="applyToJob(job)">
                        @if (applyingJobId() === job.id) { <span class="spinner" style="width:14px;height:14px;border-width:2px"></span> }
                        ⚡ Quick Apply
                      </button>
                    }
                  } @else {
                    <a routerLink="/login" class="btn btn-primary btn-sm">🔒 Login to Apply</a>
                  }
                  <a [href]="getExternalJobUrl(job)" target="_blank" class="btn btn-secondary btn-sm" rel="noopener"> View Job ↗ </a>
                </div>
              </div>
            }
 
            @if (jobs().length === 0 && !isLoading()) {
              <div class="empty-jobs">
                <p>😕 No jobs found. Try different keywords or <a routerLink="/resume">update your resume</a>.</p>
              </div>
            }
          </div>
 
          @if (totalPages() > 1) {
            <div class="pagination">
              <button class="btn btn-secondary btn-sm"
                [disabled]="currentPage() === 0" (click)="prevPage()">← Prev</button>
              <span class="page-info">Page {{ currentPage() + 1 }} of {{ totalPages() }}</span>
              <button class="btn btn-secondary btn-sm"
                [disabled]="currentPage() === totalPages() - 1" (click)="nextPage()">Next →</button>
            </div>
          }
        }
      </main>
    </div>
  `,
  styles: [`
    /* ── Naukri Auto-Apply Modal ────────────────────── */
    .modal-backdrop {
      position: fixed; inset: 0;
      background: rgba(0,0,0,0.75);
      backdrop-filter: blur(6px);
      z-index: 1000;
      display: flex; align-items: center; justify-content: center;
      animation: fadeIn 0.2s ease;
    }
    @keyframes fadeIn { from{opacity:0} to{opacity:1} }
 
    .naukri-modal {
      width: 460px; max-width: 95vw; padding: 28px;
      border-color: rgba(255,64,64,0.25) !important;
      animation: slideUp 0.25s ease;
    }
    @keyframes slideUp { from{transform:translateY(20px);opacity:0} to{transform:translateY(0);opacity:1} }
 
    .modal-header {
      display: flex; align-items: flex-start;
      justify-content: space-between; margin-bottom: 20px;
    }
    .naukri-modal-brand { display:flex; align-items:center; gap:12px; }
    .naukri-logo-modal {
      width:48px; height:48px; border-radius:12px;
      background: linear-gradient(135deg,#FF4040,#FF6B6B);
      display:flex; align-items:center; justify-content:center;
      font-weight:900; font-size:24px; color:white; flex-shrink:0;
    }
    .close-btn {
      background:rgba(255,255,255,0.06); border:1px solid rgba(255,255,255,0.1);
      color:#A0A3C4; border-radius:8px; width:32px; height:32px;
      cursor:pointer; font-size:14px; display:flex; align-items:center; justify-content:center;
    }
    .close-btn:hover { background:rgba(255,107,107,0.15); color:#FF6B6B; }
 
    .automation-info {
      display:flex; gap:14px; align-items:flex-start;
      background:rgba(108,99,255,0.06); border:1px solid rgba(108,99,255,0.15);
      border-radius:12px; padding:16px; margin-bottom:20px;
    }
    .info-icon { font-size:28px; flex-shrink:0; }
 
    /* Progress Steps */
    .auto-apply-progress { padding: 8px 0; }
    .progress-steps {
      display:flex; flex-direction:column; gap:12px;
    }
    .progress-step {
      display:flex; align-items:center; gap:12px;
      padding:10px 14px; border-radius:8px;
      border:1px solid rgba(255,255,255,0.05);
      background:rgba(255,255,255,0.02);
      transition:all 0.3s;
    }
    .progress-step.step-active {
      border-color:rgba(255,64,64,0.3);
      background:rgba(255,64,64,0.06);
    }
    .progress-step.step-done {
      border-color:rgba(0,212,170,0.2);
      background:rgba(0,212,170,0.04);
    }
    .progress-icon { font-size:18px; width:24px; text-align:center; }
    .progress-label { font-size:14px; color:#A0A3C4; }
    .progress-step.step-active .progress-label { color:#FF9999; }
    .progress-step.step-done .progress-label { color:#00D4AA; }
 
    .spinner-sm {
      display:inline-block; width:18px; height:18px;
      border:2px solid rgba(255,100,100,0.3);
      border-top-color:#FF6B6B; border-radius:50%;
      animation:spin 0.8s linear infinite;
    }
    @keyframes spin { to{transform:rotate(360deg)} }
 
    /* Result boxes */
    .result-box {
      border-radius:12px; padding:20px; text-align:center;
      margin-bottom:8px;
    }
    .result-success { background:rgba(0,212,170,0.08); border:1px solid rgba(0,212,170,0.25); }
    .result-success h3 { color:#00D4AA; margin:8px 0 4px; }
    .result-warn { background:rgba(255,184,0,0.08); border:1px solid rgba(255,184,0,0.25); }
    .result-warn h3 { color:#FFB800; margin:8px 0 4px; }
    .result-error { background:rgba(255,107,107,0.08); border:1px solid rgba(255,107,107,0.25); }
    .result-error h3 { color:#FF6B6B; margin:8px 0 4px; }
    .result-icon { font-size:36px; }
    .result-box p { color:#A0A3C4; font-size:14px; margin:0; }
 
    .btn-launch { padding:14px; font-size:15px; font-weight:700; letter-spacing:0.3px; }
    .w-full { width:100%; justify-content:center; }
 
    /* ── Job List styles ─────────────────────────────── */
    .page-header { display:flex; justify-content:space-between; align-items:center; margin-bottom:24px; }
    .page-header h1 { font-size:28px; margin-bottom:4px; }
    .auto-apply-banner {
      margin-bottom: 20px;
      padding: 14px 18px;
      border: 1px solid rgba(255,255,255,0.08);
      color: #E8EAFF;
    }
    .auto-apply-banner.success {
      background: rgba(0,212,170,0.12);
      border-color: rgba(0,212,170,0.35);
    }
    .auto-apply-banner.error {
      background: rgba(255,107,107,0.12);
      border-color: rgba(255,107,107,0.35);
    }
    .auto-apply-banner.info {
      background: rgba(108,99,255,0.12);
      border-color: rgba(108,99,255,0.35);
    }
 
    .naukri-banner {
      display:flex; align-items:center; gap:14px;
      padding:14px 20px; margin-bottom:16px;
      border-color:rgba(255,64,64,0.25) !important;
    }
    .naukri-banner-ok { border-color:rgba(0,212,170,0.25) !important; }
    .naukri-logo-sm {
      width:36px; height:36px; border-radius:8px;
      background:linear-gradient(135deg,#FF4040,#FF6B6B);
      display:flex; align-items:center; justify-content:center;
      font-weight:900; font-size:18px; color:white; flex-shrink:0;
    }
 
    .filter-bar { display:flex; align-items:center; gap:20px; padding:16px 20px; margin-bottom:24px; flex-wrap:wrap; }
    .search-box {
      display:flex; align-items:center; gap:10px;
      background:rgba(255,255,255,0.04); border:1px solid rgba(255,255,255,0.08);
      border-radius:10px; padding:10px 16px; flex:1; min-width:280px;
    }
    .search-icon { font-size:18px; }
    .search-input { background:none; border:none; outline:none; color:#F0F0FF; font-size:14px; flex:1; }
    .search-input::placeholder { color:#5A5D7A; }
    .filter-select {
      min-width: 150px;
      background: rgba(255,255,255,0.04);
      border: 1px solid rgba(255,255,255,0.08);
      color: #F0F0FF;
      border-radius: 10px;
      padding: 10px 12px;
      outline: none;
    }
 
    .tab-buttons { display:flex; gap:8px; flex-wrap:wrap; }
    .tab-btn {
      padding:10px 18px; border:1px solid rgba(255,255,255,0.08);
      border-radius:8px; background:transparent; color:#A0A3C4;
      font-size:13px; font-weight:600; cursor:pointer; transition:all 0.2s;
    }
    .tab-btn.active { background:rgba(108,99,255,0.15); border-color:rgba(108,99,255,0.4); color:#8B85FF; }
    .tab-btn-naukri { border-color:rgba(255,64,64,0.2); color:#FF9999; }
    .tab-btn-naukri.active { background:rgba(255,64,64,0.12); border-color:rgba(255,64,64,0.4); color:#FF6B6B; }
 
    .loading-container { display:flex; flex-direction:column; align-items:center; gap:16px; padding:80px; color:#A0A3C4; }
 
    .jobs-grid {
      display:grid; grid-template-columns:repeat(auto-fill,minmax(360px,1fr));
      gap:20px; margin-bottom:24px;
    }
    .job-card { padding:24px; display:flex; flex-direction:column; gap:14px; position:relative; }
    .job-card.applied { opacity:0.7; }
    .job-card.naukri-card { border-color:rgba(255,64,64,0.18) !important; }
 
    .naukri-badge {
      position:absolute; top:14px; right:14px;
      display:flex; align-items:center; gap:5px;
      background:rgba(255,64,64,0.12); border:1px solid rgba(255,64,64,0.25);
      border-radius:6px; padding:3px 8px; font-size:11px; font-weight:700; color:#FF6B6B;
    }
    .naukri-dot {
      background:linear-gradient(135deg,#FF4040,#FF6B6B);
      color:white; font-weight:900; border-radius:3px;
      padding:0 4px; font-size:11px;
    }
 
    .job-header { display:flex; justify-content:space-between; align-items:flex-start; gap:16px; }
    .company-info { display:flex; align-items:flex-start; gap:12px; flex:1; }
    .company-logo {
      width:44px; height:44px; border-radius:10px;
      background:linear-gradient(135deg,#6C63FF,#00D4AA);
      display:flex; align-items:center; justify-content:center;
      font-weight:800; font-size:18px; color:white; flex-shrink:0;
    }
    .company-logo.naukri-logo-icon { background:linear-gradient(135deg,#FF4040,#FF6B6B); }
    .job-title { font-size:16px; font-weight:700; margin-bottom:2px; }
    .company-name { color:#A0A3C4; font-size:14px; }
 
    .match-score { display:flex; flex-direction:column; align-items:center; padding:8px 14px; border-radius:10px; min-width:64px; }
    .match-score.high { background:rgba(0,212,170,0.12); border:1px solid rgba(0,212,170,0.3); }
    .match-score.medium { background:rgba(255,184,0,0.12); border:1px solid rgba(255,184,0,0.3); }
    .match-score.low { background:rgba(255,107,107,0.12); border:1px solid rgba(255,107,107,0.3); }
    .score-value { font-size:18px; font-weight:800; display:block; }
    .match-score.high .score-value { color:#00D4AA; }
    .match-score.medium .score-value { color:#FFB800; }
    .match-score.low .score-value { color:#FF6B6B; }
    .score-label { font-size:10px; color:#5A5D7A; text-transform:uppercase; }
 
    .job-meta { display:flex; flex-wrap:wrap; gap:8px; }
    .meta-chip { background:rgba(255,255,255,0.05); padding:4px 10px; border-radius:6px; font-size:12px; color:#A0A3C4; }
    .meta-chip.remote { background:rgba(0,212,170,0.1); color:#00D4AA; }
    .meta-chip.source { background:rgba(108,99,255,0.1); color:#8B85FF; font-weight:600; }
    .meta-chip.source-naukri { background:rgba(255,64,64,0.1); color:#FF6B6B; font-weight:600; }
 
    .skills-section { display:flex; flex-wrap:wrap; gap:6px; }
    .skill-tag {
      background:rgba(108,99,255,0.1); border:1px solid rgba(108,99,255,0.2);
      color:#8B85FF; padding:3px 10px; border-radius:4px; font-size:12px; font-weight:500;
    }
 
    .job-description {
      color:#A0A3C4; font-size:13px; line-height:1.6;
      display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical; overflow:hidden;
    }
 
    .job-actions { display:flex; gap:10px; margin-top:4px; flex-wrap:wrap; }
 
    .btn-naukri {
      background:linear-gradient(135deg,#FF4040,#FF6B6B); color:white;
      border:none; box-shadow:0 4px 12px rgba(255,64,64,0.3);
      display:inline-flex; align-items:center; gap:6px; text-decoration:none;
    }
    .btn-naukri:hover:not(:disabled) { transform:translateY(-1px); box-shadow:0 6px 18px rgba(255,64,64,0.4); }
    .btn-naukri-outline {
      background:transparent; border:1px solid rgba(255,64,64,0.4); color:#FF6B6B;
      text-decoration:none; display:inline-flex; align-items:center; gap:6px;
      padding:8px 14px; border-radius:8px; font-size:13px; font-weight:600;
      cursor:pointer; transition:all 0.2s;
    }
    .btn-naukri-outline:hover { background:rgba(255,64,64,0.08); }
    .tab-btn-adzuna {
      border-color: rgba(0, 212, 170, 0.35);
      color: #00D4AA;
      background: rgba(0, 212, 170, 0.08);
    }
    .tab-btn-adzuna.active {
      background: linear-gradient(135deg, rgba(0,212,170,0.2), rgba(0,163,255,0.2));
      border-color: rgba(0, 212, 170, 0.5);
    }
    .question-list { display:flex; flex-direction:column; gap:12px; margin-top:16px; }
    .question-field { display:flex; flex-direction:column; gap:6px; color:#D6D9F0; font-size:13px; }
    .question-field input, .question-field select {
      background:rgba(255,255,255,0.05); border:1px solid rgba(255,255,255,0.12);
      color:#F5F6FF; border-radius:10px; padding:10px 12px;
    }
 
    .empty-jobs { grid-column:1/-1; text-align:center; padding:60px; color:#A0A3C4; font-size:16px; }
    .logout-btn { width:100%; border:none; background:none; cursor:pointer; color:#A0A3C4; }
    .logout-btn:hover { background:rgba(255,107,107,0.1); color:#FF6B6B; }
  `]
})
export class JobListComponent implements OnInit, OnDestroy {
  private jobService = inject(JobService);
  private applicationService = inject(ApplicationService);
  private authService = inject(AuthService);
  private userService = inject(UserService);
  jobs = signal<Job[]>([]);
  allJobs = signal<Job[]>([]);
  isLoading = signal(true);
  activeTab = signal<'all' | 'matching' | 'naukri' | 'linkedin' | 'indeed' | 'adzuna'>('all');
  currentPage = signal(0);
  totalElements = signal(0);
  totalPages = signal(0);
  applyingJobId = signal<string | null>(null);
  daysFilter = signal<number | null>(7);
  searchKeyword = '';
  private searchTimer: ReturnType<typeof setTimeout> | null = null;

  // Auto-Apply modal
  showNaukriModal = signal(false);
  modalJob = signal<Job | null>(null);
  isAutoApplying = signal(false);
  autoApplyStepIndex = signal(0);
  autoApplyStatus = signal('');
  autoApplyResult = signal<AutoApplyResponse | null>(null);
  pendingQuestions = signal<AutoApplyQuestion[]>([]);
  questionAnswers = signal<Record<string, string>>({});
  autoApplyNotice = signal<{ type: 'success' | 'error' | 'info'; message: string } | null>(null);
  naukriEmail = signal('');
  jobStats = signal<Record<string, number>>({});
  pendingApprovalJob = signal<Application | null>(null);
  private approvalCheckTimer: any;

  get autoApplySteps() {
    const srcName = this.getModalSourceName();
    return [
      { icon: '🌐', label: `Connecting to ${srcName}` },
      { icon: '🔑', label: `Logging in with your credentials` },
      { icon: '🔍', label: 'Loading job page' },
      { icon: '🖱️', label: 'Clicking Apply button' },
    ];
  }

  get currentUser() { return this.authService.currentUser(); }

  isSourceConnected(source: string | undefined): boolean {
    if (!source) return false;
    if (source === 'NAUKRI') return this.currentUser?.naukriConnected === true;
    if (source === 'LINKEDIN') return this.currentUser?.linkedinConnected === true;
    if (source === 'INDEED') return this.currentUser?.indeedConnected === true;
    return false;
  }

  isNaukriConnected(): boolean { return this.isSourceConnected('NAUKRI'); }

  getModalSourceName(): string {
    const src = this.modalJob()?.source;
    if (src === 'LINKEDIN') return 'LinkedIn';
    if (src === 'INDEED') return 'Indeed';
    if (src === 'ADZUNA') return 'Adzuna';
    return 'Naukri';
  }

  getSourceEmail(source: string | undefined): string {
    const user = this.currentUser;
    if (source === 'LINKEDIN') return user?.linkedinEmail || 'saved LinkedIn email';
    if (source === 'INDEED') return user?.indeedEmail || 'saved Indeed email';
    if (source === 'NAUKRI') return user?.naukriEmail || 'saved Naukri email';
    if (source === 'ADZUNA') return 'official Adzuna feed';
    return 'your saved credentials';
  }

  getManualJobUrl(): string {
    const resultUrl = this.autoApplyResult()?.url?.trim() || '';
    const modalUrl = this.modalJob()?.jobUrl?.trim() || '';
    const job = this.modalJob();
    const source = job?.source;

    if (source !== 'NAUKRI') {
      return resultUrl || modalUrl;
    }

    if (this.isValidNaukriJobUrl(resultUrl)) {
      return resultUrl;
    }

    if (this.isValidNaukriJobUrl(modalUrl)) {
      return modalUrl;
    }

    const normalizedResult = this.normalizeNaukriJobUrl(resultUrl);
    if (this.isValidNaukriJobUrl(normalizedResult)) {
      return normalizedResult;
    }

    const normalizedModal = this.normalizeNaukriJobUrl(modalUrl);
    if (this.isValidNaukriJobUrl(normalizedModal)) {
      return normalizedModal;
    }

    return this.buildNaukriFallbackUrl(
      job?.title || '',
      job?.company || '',
      job?.location || ''
    );
  }

  getExternalJobUrl(job: Job): string {
    if (job.source === 'NAUKRI') {
      return this.normalizeNaukriJobUrl(job.jobUrl || '');
    }

    if (job.source === 'LINKEDIN') {
      return this.buildLinkedInFallbackUrl(job.title || '', job.company || '', job.location || '');
    }

    return job.jobUrl || '';
  }

  hasSourceJobs(source: string): boolean { return this.sourceJobCount(source) > 0; }
  sourceJobCount(source: string): number {
    return this.jobStats()[source] || 0;
  }

  ngOnInit() {
    this.jobService.getJobStats().subscribe({
      next: (stats) => this.jobStats.set(stats),
      error: () => { }
    });
    this.loadJobs();
    if (this.currentUser) {
      this.refreshJobsInBackground();
    }
    if (this.currentUser && this.isSourceConnected('NAUKRI')) {
      this.userService.getNaukriCredentials().subscribe({
        next: (c) => this.naukriEmail.set(c.email), error: () => { }
      });
    }
    if (this.currentUser) {
      this.startApprovalCheck();
    }
  }
 
  ngOnDestroy() {
    if (this.approvalCheckTimer) clearInterval(this.approvalCheckTimer);
  }
 
  startApprovalCheck() {
    // Check for jobs awaiting approval every 30 seconds
    this.checkAwaitingApproval();
    this.approvalCheckTimer = setInterval(() => this.checkAwaitingApproval(), 30000);
  }
 
  checkAwaitingApproval() {
    if (!this.currentUser || this.pendingApprovalJob() || this.showNaukriModal()) return;
 
    this.applicationService.getApplications(0, 1, 'AWAITING_APPROVAL').subscribe({
      next: (page) => {
        if (page.content.length > 0) {
          this.pendingApprovalJob.set(page.content[0]);
        }
      },
      error: () => {
        this.pendingApprovalJob.set(null);
      }
    });
  }
 
  closeApprovalModal() {
    this.pendingApprovalJob.set(null);
  }
 
  approveApplication(app: Application) {
    this.closeApprovalModal();
    // Resolve the job details to open the regular auto-apply modal
    this.jobService.getJobById(app.jobId).subscribe({
      next: (job) => this.openAutoApplyModal(job)
    });
  }
 
  rejectApplication(app: Application) {
    this.applicationService.updateStatus(app.id, 'SKIPPED', 'User rejected auto-apply').subscribe({
      next: () => this.closeApprovalModal(),
      error: () => this.closeApprovalModal()
    });
  }
 
  getBrandGradient(source: string | undefined): string {
    if (source === 'LINKEDIN') return 'linear-gradient(135deg, #0A66C2, #408FFB)';
    if (source === 'INDEED') return 'linear-gradient(135deg, #2164f4, #5a8efb)';
    if (source === 'ADZUNA') return 'linear-gradient(135deg, #00D4AA, #00A3FF)';
    return 'linear-gradient(135deg, #FF4040, #FF6B6B)';
  }
 
  getBrandIcon(source: string | undefined): string {
    if (source === 'LINKEDIN') return 'in';
    if (source === 'INDEED') return 'I';
    if (source === 'ADZUNA') return 'A';
    return 'N';
  }

  refreshJobsInBackground() {
    if (!this.currentUser) return;

    this.jobService.refreshJobs().subscribe({
      next: (result) => {
        this.autoApplyNotice.set({
          type: 'info',
          message: result.message
        });
        this.jobService.getJobStats().subscribe({
          next: (stats) => this.jobStats.set(stats),
          error: () => { }
        });
        this.loadJobs(true);
      },
      error: () => { }
    });
  }

  loadJobs(reset = false) {
    if (reset) {
      this.currentPage.set(0);
      this.jobs.set([]);
      this.allJobs.set([]);
    }

    this.isLoading.set(true);

    let obs;
    const tab = this.activeTab();
    if (tab === 'matching') {
      if (!this.currentUser) {
        this.activeTab.set('all');
        this.isLoading.set(false);
        return;
      }
      obs = this.jobService.getMatchingJobs(this.currentPage(), 20);
    } else {
      const sourceFilter = (tab === 'naukri' || tab === 'linkedin' || tab === 'indeed' || tab === 'adzuna') ? tab : undefined;
      obs = this.jobService.getJobs(
        this.currentPage(),
        20,
        this.searchKeyword || undefined,
        sourceFilter,
        this.daysFilter() ?? undefined
      );
    }

    obs.subscribe({
      next: (page: any) => {
        this.jobs.set(page.content);
        this.allJobs.set(page.content);
        this.totalElements.set(page.totalElements);
        this.totalPages.set(page.totalPages);
        this.isLoading.set(false);
      },
      error: () => this.isLoading.set(false)
    });
  }

  setTab(tab: 'all' | 'matching' | 'naukri' | 'linkedin' | 'indeed' | 'adzuna') {
    this.activeTab.set(tab);
    this.currentPage.set(0);
    this.loadJobs();
  }

  onSearch() {
    if (this.searchTimer) clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(() => {
      this.currentPage.set(0);
      this.loadJobs();
    }, 400);
  }

  setDaysFilter(value: number | null) {
    this.daysFilter.set(value);
    this.currentPage.set(0);
    this.loadJobs();
  }

  applyToJob(job: Job) {
    this.applyingJobId.set(job.id);
    this.autoApplyNotice.set(null);
    this.applicationService.createApplication(job.id, true).subscribe({
      next: () => {
        this.applyingJobId.set(null);
        job.isApplied = true;
        this.jobs.update((list: Job[]) => [...list]);
      },
      error: () => this.applyingJobId.set(null)
    });
  }

  autoApplyFromCard(job: Job) {
    this.applyingJobId.set(job.id);
    this.autoApplyNotice.set({
      type: 'info',
      message: `Auto-applying to ${job.title}. We’ll only show the final result here.`
    });

    this.jobService.autoApplyToJob(job.id).subscribe({
      next: (result) => {
        this.applyingJobId.set(null);

        if (result.status === 'SUCCESS' || result.message.toLowerCase().includes('already applied')) {
          job.isApplied = true;
          this.jobs.update((list: Job[]) => [...list]);
        }

        this.autoApplyNotice.set({
          type: result.status === 'SUCCESS'
            ? 'success'
            : result.status === 'ALREADY_APPLIED_OR_EXPIRED' || result.status === 'EXTERNAL_APPLY'
              ? 'info'
              : 'error',
          message: result.message
        });
      },
      error: (err: any) => {
        this.applyingJobId.set(null);
        this.autoApplyNotice.set({
          type: 'error',
          message: err?.error?.message || 'Auto-apply failed. Please try again.'
        });
      }
    });
  }

  openAutoApplyModal(job: Job) {
    this.modalJob.set(job);
    this.showNaukriModal.set(true);
    this.isAutoApplying.set(false);
    this.autoApplyResult.set(null);
    this.pendingQuestions.set([]);
    this.questionAnswers.set({});
    this.autoApplyStepIndex.set(0);
    this.autoApplyStatus.set('');
  }

  /**
   * Triggers server-side Playwright automation:
   * logs into Naukri and clicks Apply — no manual login needed.
   */
  startAutoApply() {
    const job = this.modalJob();
    if (!job) return;

    this.isAutoApplying.set(true);
    this.autoApplyStepIndex.set(0);
    this.autoApplyStatus.set('Launching headless browser...');

    // Animate steps progressively while waiting (~25s total)
    const srcName = this.getModalSourceName();
    const timings = [0, 6000, 13000, 20000];
    const msgs = [
      `Connecting to ${srcName}...`,
      'Logging in with your saved credentials...',
      'Opening the job page...',
      'Looking for the Apply button...'
    ];
    const timers: ReturnType<typeof setTimeout>[] = [];
    timings.forEach((delay, i) => {
      timers.push(setTimeout(() => {
        if (this.isAutoApplying()) {
          this.autoApplyStepIndex.set(i);
          this.autoApplyStatus.set(msgs[i]);
        }
      }, delay));
    });

    // The backend's auto-apply orchestrator now handles application tracking idempotently.
    // Removing the redundant separate createApplication call to avoid race conditions.
    this.jobService.autoApplyToJob(job.id, this.questionAnswers()).subscribe({
      next: (result) => {
        timers.forEach(t => clearTimeout(t));
        this.isAutoApplying.set(false);
        this.handleAutoApplyResult(result, job);
      },
      error: (err: any) => {
        timers.forEach(t => clearTimeout(t));
        this.isAutoApplying.set(false);
        this.autoApplyResult.set({
          status: 'ERROR',
          message: err?.error?.message || `Auto-apply failed. Please apply manually on ${srcName}.`
        });
      }
    });
  }

  closeModal() {
    if (this.isAutoApplying()) return;
    this.showNaukriModal.set(false);
    this.modalJob.set(null);
    this.autoApplyResult.set(null);
    this.pendingQuestions.set([]);
    this.questionAnswers.set({});
  }

  setQuestionAnswer(key: string, value: string) {
    this.questionAnswers.update(current => ({ ...current, [key]: value }));
  }

  submitQuestionAnswers() {
    const job = this.modalJob();
    if (!job || this.pendingQuestions().some(question => !(this.questionAnswers()[question.key] || '').trim())) {
      return;
    }
    this.startAutoApply();
  }

  private handleAutoApplyResult(result: AutoApplyResponse, job: Job) {
    this.autoApplyResult.set(result);
    if (result.status === 'QUESTIONS_REQUIRED' || result.status === 'MANUAL_APPLY_REQUIRED') {
      const questions = result.questions || [];
      this.pendingQuestions.set(questions);
      const currentAnswers = { ...this.questionAnswers() };
      questions.forEach(question => {
        if (!(question.key in currentAnswers)) {
          currentAnswers[question.key] = '';
        }
      });
      this.questionAnswers.set(currentAnswers);
      return;
    }

    this.pendingQuestions.set([]);
    if (result.status === 'SUCCESS') {
      job.isApplied = true;
      this.jobs.update((list: Job[]) => [...list]);
    }
  }

  prevPage() { this.currentPage.update((p: number) => p - 1); this.loadJobs(); }
  nextPage() { this.currentPage.update((p: number) => p + 1); this.loadJobs(); }

  getTopSkills(skills: string): string[] {
    return skills.split(',').map((s: string) => s.trim()).slice(0, 5);
  }

  getExcerpt(text: string): string {
    return text ? text.substring(0, 120) + '...' : '';
  }

  getScoreClass(score: number): string {
    if (score >= 80) return 'high';
    if (score >= 60) return 'medium';
    return 'low';
  }

  private normalizeNaukriJobUrl(url: string): string {
    if (!url) return '';

    const normalized = url.trim();
    const lowered = normalized.toLowerCase();
    if (
      lowered.startsWith('http') &&
      lowered.includes('naukri.com') &&
      !lowered.includes('/homepage') &&
      !lowered.includes('/dashboard') &&
      !lowered.includes('/mnjuser/') &&
      !lowered.includes('/nlogin/') &&
      (lowered.includes('job-listings') || lowered.includes('/jd/'))
    ) {
      return normalized;
    }

    const match = normalized.match(/(\d{8,})/);
    return match ? `https://www.naukri.com/job-listings-${match[1]}` : normalized;
  }

  private isValidNaukriJobUrl(url: string): boolean {
    if (!url) return false;

    const lowered = url.toLowerCase();
    return (
      lowered.startsWith('http') &&
      lowered.includes('naukri.com') &&
      !lowered.includes('/homepage') &&
      !lowered.includes('/dashboard') &&
      !lowered.includes('/mnjuser/') &&
      !lowered.includes('/nlogin/') &&
      (lowered.includes('job-listings') || lowered.includes('/jd/'))
    );
  }

  private buildNaukriFallbackUrl(title: string, company: string, location: string): string {
    const query = encodeURIComponent([title, company].filter(Boolean).join(' ').trim());
    const titleSlug = this.slugify(title);
    const locationSlug = this.slugify(location);

    if (titleSlug && locationSlug) {
      return `https://www.naukri.com/${titleSlug}-jobs-in-${locationSlug}?k=${query}`;
    }

    if (titleSlug) {
      return `https://www.naukri.com/${titleSlug}-jobs?k=${query}`;
    }

    return `https://www.naukri.com/jobs-in-india?k=${query}`;
  }

  private buildLinkedInFallbackUrl(title: string, company: string, location: string): string {
    const keywords = encodeURIComponent([title, company].filter(Boolean).join(' ').trim());
    const loc = encodeURIComponent(location || '');
    return `https://www.linkedin.com/jobs/search/?keywords=${keywords}&location=${loc}&sortBy=DD`;
  }

  private slugify(value: string): string {
    return value
      .toLowerCase()
      .trim()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/(^-|-$)/g, '');
  }

  logout() { this.authService.logout(); }
}
