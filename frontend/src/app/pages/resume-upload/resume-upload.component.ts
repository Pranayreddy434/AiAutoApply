import { Component, ChangeDetectionStrategy, signal, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, Router } from '@angular/router';
import { UserService } from '../../services/user.service';
import { AuthService } from '../../services/auth.service';
import { JobService } from '../../services/job.service';

@Component({
  selector: 'app-resume-upload',
  standalone: true,
  imports: [CommonModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="page-wrapper">
      <nav class="sidebar">
        <div class="sidebar-logo gradient-text">⚡ AutoApply AI</div>
        <a routerLink="/dashboard" class="nav-item" id="nav-dashboard"><span class="nav-icon">📊</span> Dashboard</a>
        <a routerLink="/jobs" class="nav-item" id="nav-jobs"><span class="nav-icon">💼</span> Job Matches</a>
        <a routerLink="/resume" class="nav-item active" id="nav-resume"><span class="nav-icon">📄</span> Resume</a>
        <a routerLink="/applications" class="nav-item" id="nav-applications"><span class="nav-icon">📋</span> Applications</a>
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
            <h1>Resume Upload &amp; Parser</h1>
            <p style="color:#A0A3C4">Upload your resume to enable AI job matching + Naukri job search</p>
          </div>
        </div>

        <div class="content-grid">
          <!-- Upload Zone -->
          <div class="upload-section glass-card">
            <h3 class="section-title">📤 Upload Resume</h3>

            @if (!uploadSuccess()) {
              <div
                class="drop-zone"
                [class.drag-over]="isDragging()"
                (dragover)="onDragOver($event)"
                (dragleave)="onDragLeave()"
                (drop)="onDrop($event)"
                (click)="fileInput.click()"
                id="resume-drop-zone">
                <div class="drop-zone-content">
                  <div class="drop-icon">📁</div>
                  <h4>Drop your resume here or click to browse</h4>
                  <p>Supports PDF and DOCX files up to 10MB</p>
                  @if (selectedFile()) {
                    <div class="selected-file">
                      📎 {{ selectedFile()!.name }} ({{ formatFileSize(selectedFile()!.size) }})
                    </div>
                  }
                </div>
              </div>

              <input
                type="file"
                #fileInput
                id="resume-file-input"
                accept=".pdf,.doc,.docx"
                (change)="onFileSelect($event)"
                style="display:none">

              @if (errorMessage()) {
                <div class="alert alert-error">⚠️ {{ errorMessage() }}</div>
              }

              <button
                class="btn btn-primary w-full"
                id="upload-btn"
                [disabled]="!selectedFile() || isUploading()"
                (click)="uploadFile()">
                @if (isUploading()) {
                  <span class="spinner" style="width:18px;height:18px;border-width:2px"></span>
                  Parsing resume with AI...
                } @else {
                  🚀 Upload &amp; Parse Resume
                }
              </button>
            } @else {
              <div class="success-state">
                <div class="success-icon">✅</div>
                <h3>Resume Parsed Successfully!</h3>
                <p>AI has extracted your skills and experience.</p>

                <!-- Search Statuses -->
                <div class="naukri-status" [class]="getSearchStatusClass(naukriSearching(), naukriJobsFound())">
                  @if (naukriSearching()) {
                    <span class="spinner" style="width:16px;height:16px;border-width:2px;display:inline-block;margin-right:8px;"></span>
                    <strong>Searching Naukri</strong> for jobs matching your skills...
                  } @else if (naukriJobsFound() > 0) {
                    <span class="naukri-icon">🟢</span>
                    <strong>{{ naukriJobsFound() }} Naukri jobs found</strong>!
                  } @else if (naukriSearchDone()) {
                    <span class="naukri-icon">🟡</span> Naukri jobs ready.
                  }
                </div>

                <div class="naukri-status" [class]="getSearchStatusClass(linkedinSearching(), linkedinJobsFound())" style="margin-top: 8px;">
                  @if (linkedinSearching()) {
                    <span class="spinner" style="width:16px;height:16px;border-width:2px;display:inline-block;margin-right:8px;border-top-color:#0077b5;"></span>
                    <strong style="color: #0077b5;">Searching LinkedIn</strong> for jobs matching your skills...
                  } @else if (linkedinJobsFound() > 0) {
                    <span class="naukri-icon">🟢</span>
                    <strong style="color: #0077b5;">{{ linkedinJobsFound() }} LinkedIn jobs found</strong>!
                  } @else if (linkedinSearchDone()) {
                    <span class="naukri-icon">🟡</span> LinkedIn jobs ready.
                  }
                </div>

                <div class="naukri-status" [class]="getSearchStatusClass(indeedSearching(), indeedJobsFound())" style="margin-top: 8px;">
                  @if (indeedSearching()) {
                    <span class="spinner" style="width:16px;height:16px;border-width:2px;display:inline-block;margin-right:8px;border-top-color:#003a9b;"></span>
                    <strong style="color: #003a9b;">Searching Indeed</strong> for jobs matching your skills...
                  } @else if (indeedJobsFound() > 0) {
                    <span class="naukri-icon">🟢</span>
                    <strong style="color: #003a9b;">{{ indeedJobsFound() }} Indeed jobs found</strong>!
                  } @else if (indeedSearchDone()) {
                    <span class="naukri-icon">🟡</span> Indeed jobs ready.
                  }
                </div>

                <div class="success-actions" style="margin-top: 16px;">
                  <button class="btn btn-secondary btn-sm" (click)="resetUpload()">Upload New Resume</button>
                  @if (totalJobsFound() > 0) {
                    <a routerLink="/jobs" class="btn btn-primary btn-sm" id="view-naukri-jobs-btn" style="background: linear-gradient(135deg, #6C63FF, #8B85FF);">
                      🔍 View {{ totalJobsFound() }} Matching Jobs
                    </a>
                  } @else {
                    <a routerLink="/jobs" class="btn btn-primary btn-sm" id="find-jobs-cta">🔍 Find Matching Jobs</a>
                  }
                </div>
              </div>
            }
          </div>

          <!-- Extracted Data -->
          <div class="parsed-section">
            @if (parsedUser()) {
              <div class="glass-card parsed-card animate-fade-in">
                <h3 class="section-title">🤖 AI-Extracted Data</h3>

                <div class="data-field">
                  <label>💡 Skills Detected</label>
                  <div class="skills-wrapper">
                    @for (skill of getSkillsList(parsedUser()?.skills); track skill) {
                      <span class="skill-tag">{{ skill }}</span>
                    }
                  </div>
                </div>

                @if (parsedUser()?.experience) {
                  <div class="data-field">
                    <label>💼 Experience Summary</label>
                    <p class="data-text">{{ parsedUser()?.experience }}</p>
                  </div>
                }

                @if (parsedUser()?.technologies) {
                  <div class="data-field">
                    <label>🔧 Technologies</label>
                    <p class="data-text">{{ parsedUser()?.technologies }}</p>
                  </div>
                }

                @if (parsedUser()?.jobTitles) {
                  <div class="data-field">
                    <label>👔 Previous Job Titles</label>
                    <p class="data-text">{{ parsedUser()?.jobTitles }}</p>
                  </div>
                }

                @if (parsedUser()?.yearsOfExperience) {
                  <div class="data-field">
                    <label>📅 Years of Experience</label>
                    <p class="data-text">{{ parsedUser()?.yearsOfExperience }} years</p>
                  </div>
                }

                <!-- Naukri Search Banner inside parsed card -->
                @if (naukriSearchDone() && naukriJobsFound() > 0) {
                  <div class="naukri-results-banner">
                    <div class="naukri-logo">N</div>
                    <div>
                      <strong>{{ naukriJobsFound() }} Naukri Jobs Added</strong>
                      <p>Jobs matched to your skills are now on your board</p>
                    </div>
                    <a routerLink="/jobs" class="btn btn-naukri btn-sm">View →</a>
                  </div>
                }
              </div>
            } @else if (currentUser()?.resumeUrl) {
              <div class="glass-card parsed-card">
                <h3 class="section-title">📊 Your Current Resume Data</h3>
                <div class="data-field">
                  <label>💡 Skills</label>
                  <div class="skills-wrapper">
                    @for (skill of getSkillsList(currentUser()?.skills); track skill) {
                      <span class="skill-tag">{{ skill }}</span>
                    }
                  </div>
                </div>
                @if (currentUser()?.experience) {
                  <div class="data-field">
                    <label>💼 Experience</label>
                    <p class="data-text">{{ currentUser()?.experience }}</p>
                  </div>
                }
                <div class="existing-resume">
                  <span>✅ You have a resume uploaded</span>
                  <button class="btn btn-secondary btn-sm" (click)="clearForNewUpload()">Upload New →</button>
                </div>

                <!-- Manual Job Search for existing users -->
                <div class="naukri-manual-section">
                  <div style="display:flex;align-items:center;gap:12px;flex-wrap:wrap;">
                    <div class="naukri-logo-sm" style="background: linear-gradient(135deg, #6C63FF, #8B85FF);">🔍</div>
                    <div style="flex:1">
                      <strong style="color:#F0F0FF;font-size:14px;">Find New Jobs</strong>
                      <p style="color:#A0A3C4;font-size:12px;margin:2px 0 0">Search Naukri, LinkedIn, and Indeed based on your skills</p>
                    </div>
                    <button
                      class="btn btn-primary btn-sm"
                      id="manual-naukri-search-btn"
                      [disabled]="naukriSearching() || linkedinSearching() || indeedSearching()"
                      (click)="triggerJobSearches()">
                      @if (naukriSearching() || linkedinSearching() || indeedSearching()) {
                        <span class="spinner" style="width:14px;height:14px;border-width:2px"></span> Searching...
                      } @else {
                        🔍 Search Platforms
                      }
                    </button>
                  </div>

                  @if (naukriSearchDone() || linkedinSearchDone() || indeedSearchDone()) {
                    <div class="naukri-status" [class]="getSearchStatusClass(naukriSearching(), naukriJobsFound())" style="margin-top:12px">
                      @if (naukriJobsFound() > 0) {
                        <span class="naukri-icon">🟢</span> {{ naukriJobsFound() }} Naukri jobs found
                      } @else {
                        Naukri search complete
                      }
                    </div>
                    
                    <div class="naukri-status" [class]="getSearchStatusClass(linkedinSearching(), linkedinJobsFound())" style="margin-top:8px">
                      @if (linkedinJobsFound() > 0) {
                        <span class="naukri-icon">🟢</span> {{ linkedinJobsFound() }} LinkedIn jobs found
                      } @else {
                        LinkedIn search complete
                      }
                    </div>

                    <div class="naukri-status" [class]="getSearchStatusClass(indeedSearching(), indeedJobsFound())" style="margin-top:8px">
                      @if (indeedJobsFound() > 0) {
                        <span class="naukri-icon">🟢</span> {{ indeedJobsFound() }} Indeed jobs found
                      } @else {
                        Indeed search complete
                      }
                    </div>
                    
                    <a routerLink="/jobs" class="btn btn-naukri btn-sm" style="margin-top: 12px; display: block; text-align: center; background: linear-gradient(135deg, #6C63FF, #8B85FF);">
                      View {{ totalJobsFound() }} Matching Jobs →
                    </a>
                  }
                </div>
              </div>
            } @else {
              <div class="glass-card tips-card">
                <h3 class="section-title">💡 Tips for Best Results</h3>
                <ul class="tips-list">
                  <li>Use a well-structured resume with clear sections</li>
                  <li>List skills as keywords for better AI matching</li>
                  <li>Include years of experience and technologies used</li>
                  <li>Mention specific technologies and frameworks</li>
                  <li>Keep the file under 10MB (PDF preferred)</li>
                </ul>
                <div class="naukri-info-box">
                  <div class="naukri-logo-sm">N</div>
                  <p>After uploading, we'll automatically search <strong>Naukri</strong> for jobs matching your skills!</p>
                </div>
              </div>
            }
          </div>
        </div>
      </main>
    </div>
  `,
  styles: [`
    .page-header { margin-bottom: 24px; }
    .page-header h1 { font-size: 28px; margin-bottom: 4px; }

    .content-grid {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 24px;
      align-items: start;
    }

    .upload-section { padding: 28px; }
    .section-title { font-size: 18px; margin-bottom: 20px; }

    .drop-zone {
      border: 2px dashed rgba(108, 99, 255, 0.3);
      border-radius: 14px;
      padding: 48px;
      text-align: center;
      cursor: pointer;
      transition: all 0.2s;
      margin-bottom: 20px;
    }

    .drop-zone:hover, .drop-zone.drag-over {
      border-color: #6C63FF;
      background: rgba(108, 99, 255, 0.05);
    }

    .drop-icon { font-size: 48px; margin-bottom: 16px; }

    .drop-zone-content h4 { margin-bottom: 8px; }
    .drop-zone-content p { color: #A0A3C4; font-size: 14px; margin-bottom: 0; }

    .selected-file {
      margin-top: 16px;
      background: rgba(108,99,255,0.1);
      border-radius: 8px;
      padding: 10px 16px;
      font-size: 14px;
      color: #8B85FF;
    }

    .alert {
      padding: 14px;
      border-radius: 10px;
      margin-bottom: 16px;
      font-size: 14px;
    }
    .alert-error { background: rgba(255,107,107,0.1); border: 1px solid rgba(255,107,107,0.3); color: #FF9999; }

    .w-full { width: 100%; justify-content: center; }

    .success-state {
      text-align: center;
      padding: 24px;
    }

    .success-icon { font-size: 56px; margin-bottom: 16px; }
    .success-state h3 { margin-bottom: 8px; }
    .success-state p { color: #A0A3C4; margin-bottom: 16px; }
    .success-actions { display: flex; gap: 12px; justify-content: center; margin-top: 16px; }

    /* Naukri Status Badge */
    .naukri-status {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 8px;
      padding: 12px 20px;
      border-radius: 10px;
      font-size: 14px;
      margin: 16px 0;
      animation: fadeIn 0.3s ease;
    }
    .naukri-status.searching {
      background: rgba(255,184,0,0.08);
      border: 1px solid rgba(255,184,0,0.2);
      color: #FFB800;
    }
    .naukri-status.found {
      background: rgba(0,212,170,0.08);
      border: 1px solid rgba(0,212,170,0.2);
      color: #00D4AA;
    }
    .naukri-status.done {
      background: rgba(108,99,255,0.08);
      border: 1px solid rgba(108,99,255,0.2);
      color: #8B85FF;
    }
    .naukri-icon { font-size: 16px; }

    /* Naukri CTA Button */
    .btn-naukri {
      background: linear-gradient(135deg, #FF4040, #FF6B6B);
      color: white;
      border: none;
      box-shadow: 0 4px 15px rgba(255,64,64,0.3);
    }
    .btn-naukri:hover:not(:disabled) {
      background: linear-gradient(135deg, #e03030, #FF5252);
      box-shadow: 0 6px 20px rgba(255,64,64,0.4);
      transform: translateY(-1px);
    }

    /* Naukri Results Banner */
    .naukri-results-banner {
      display: flex;
      align-items: center;
      gap: 14px;
      padding: 14px 16px;
      background: rgba(255,64,64,0.06);
      border: 1px solid rgba(255,64,64,0.2);
      border-radius: 12px;
      margin-top: 20px;
    }
    .naukri-results-banner strong { display: block; color: #FF6B6B; font-size: 14px; }
    .naukri-results-banner p { color: #A0A3C4; font-size: 12px; margin: 2px 0 0; }

    /* Naukri Logo Badge */
    .naukri-logo {
      width: 40px;
      height: 40px;
      border-radius: 8px;
      background: linear-gradient(135deg, #FF4040, #FF6B6B);
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 900;
      font-size: 20px;
      color: white;
      flex-shrink: 0;
    }
    .naukri-logo-sm {
      width: 32px;
      height: 32px;
      border-radius: 6px;
      background: linear-gradient(135deg, #FF4040, #FF6B6B);
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 900;
      font-size: 16px;
      color: white;
      flex-shrink: 0;
    }

    /* Manual Naukri section for users with existing resume */
    .naukri-manual-section {
      margin-top: 20px;
      padding: 16px;
      background: rgba(255,64,64,0.04);
      border: 1px solid rgba(255,64,64,0.12);
      border-radius: 12px;
    }

    /* Naukri Info Box in tips */
    .naukri-info-box {
      display: flex;
      align-items: center;
      gap: 12px;
      margin-top: 20px;
      padding: 14px;
      background: rgba(255,64,64,0.06);
      border: 1px solid rgba(255,64,64,0.15);
      border-radius: 10px;
      font-size: 13px;
      color: #A0A3C4;
    }
    .naukri-info-box strong { color: #FF6B6B; }

    .parsed-card { padding: 28px; }
    .tips-card { padding: 28px; }

    .data-field { margin-bottom: 20px; }
    .data-field label {
      display: block;
      font-size: 12px;
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.5px;
      color: #A0A3C4;
      margin-bottom: 8px;
    }
    .data-text { color: #C0C3E0; font-size: 14px; line-height: 1.7; }

    .skills-wrapper { display: flex; flex-wrap: wrap; gap: 8px; }

    .skill-tag {
      background: rgba(108, 99, 255, 0.1);
      border: 1px solid rgba(108, 99, 255, 0.2);
      color: #8B85FF;
      padding: 4px 12px;
      border-radius: 6px;
      font-size: 13px;
      font-weight: 500;
    }

    .tips-list {
      list-style: none;
      display: flex;
      flex-direction: column;
      gap: 12px;
    }

    .tips-list li {
      color: #A0A3C4;
      font-size: 14px;
      padding-left: 20px;
      position: relative;
    }

    .tips-list li::before {
      content: '✅';
      position: absolute;
      left: 0;
    }

    .existing-resume {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 14px;
      background: rgba(0,212,170,0.05);
      border-radius: 10px;
      border: 1px solid rgba(0,212,170,0.2);
      margin-top: 16px;
      font-size: 14px;
      color: #00D4AA;
    }

    .sidebar-bottom { margin-top: auto; }
    .logout-btn { width: 100%; border: none; background: none; cursor: pointer; color: #A0A3C4; }
    .logout-btn:hover { background: rgba(255,107,107,0.1); color: #FF6B6B; }

    @keyframes fadeIn { from { opacity: 0; transform: translateY(4px); } to { opacity: 1; transform: translateY(0); } }

    @media (max-width: 900px) {
      .content-grid { grid-template-columns: 1fr; }
    }
  `]
})
export class ResumeUploadComponent {
  private userService = inject(UserService);
  private authService = inject(AuthService);
  private jobService = inject(JobService);

  currentUser = this.authService.currentUser;
  selectedFile = signal<File | null>(null);
  isUploading = signal(false);
  uploadSuccess = signal(false);
  errorMessage = signal('');
  parsedUser = signal<any>(null);
  isDragging = signal(false);

  // Search state
  naukriSearching = signal(false);
  naukriSearchDone = signal(false);
  naukriJobsFound = signal(0);

  linkedinSearching = signal(false);
  linkedinSearchDone = signal(false);
  linkedinJobsFound = signal(0);

  indeedSearching = signal(false);
  indeedSearchDone = signal(false);
  indeedJobsFound = signal(0);

  onFileSelect(event: Event) {
    const input = event.target as HTMLInputElement;
    if (input.files?.[0]) this.setFile(input.files[0]);
  }

  onDragOver(event: DragEvent) {
    event.preventDefault();
    this.isDragging.set(true);
  }

  onDragLeave() { this.isDragging.set(false); }

  onDrop(event: DragEvent) {
    event.preventDefault();
    this.isDragging.set(false);
    if (event.dataTransfer?.files[0]) this.setFile(event.dataTransfer.files[0]);
  }

  setFile(file: File) {
    const allowed = ['application/pdf', 'application/msword', 'application/vnd.openxmlformats-officedocument.wordprocessingml.document'];
    if (!allowed.includes(file.type) && !file.name.match(/\.(pdf|doc|docx)$/i)) {
      this.errorMessage.set('Only PDF and DOCX files are allowed');
      return;
    }
    if (file.size > 10 * 1024 * 1024) {
      this.errorMessage.set('File size must be less than 10MB');
      return;
    }
    this.selectedFile.set(file);
    this.errorMessage.set('');
  }

  uploadFile() {
    if (!this.selectedFile()) return;
    this.isUploading.set(true);
    this.errorMessage.set('');

    this.userService.uploadResume(this.selectedFile()!).subscribe({
      next: (user) => {
        this.isUploading.set(false);
        this.uploadSuccess.set(true);
        this.parsedUser.set(user);
        this.authService.updateStoredUser(user);
        // Auto-trigger searches after successful resume parse
        this.triggerJobSearches();
      },
      error: (err) => {
        this.isUploading.set(false);
        this.errorMessage.set(err?.error?.message || 'Upload failed. Please try again.');
      }
    });
  }

  triggerJobSearches() {
    this.naukriSearching.set(true);
    this.naukriSearchDone.set(false);
    this.naukriJobsFound.set(0);

    this.linkedinSearching.set(true);
    this.linkedinSearchDone.set(false);
    this.linkedinJobsFound.set(0);

    this.indeedSearching.set(true);
    this.indeedSearchDone.set(false);
    this.indeedJobsFound.set(0);

    this.jobService.searchNaukriJobs().subscribe({
      next: (result) => {
        this.naukriSearching.set(false);
        this.naukriSearchDone.set(true);
        this.naukriJobsFound.set(result.jobsFound || 0);
      },
      error: () => {
        this.naukriSearching.set(false);
        this.naukriSearchDone.set(true);
      }
    });

    this.jobService.searchLinkedinJobs().subscribe({
      next: (result) => {
        this.linkedinSearching.set(false);
        this.linkedinSearchDone.set(true);
        this.linkedinJobsFound.set(result.jobsFound || 0);
      },
      error: () => {
        this.linkedinSearching.set(false);
        this.linkedinSearchDone.set(true);
      }
    });

    this.jobService.searchIndeedJobs().subscribe({
      next: (result) => {
        this.indeedSearching.set(false);
        this.indeedSearchDone.set(true);
        this.indeedJobsFound.set(result.jobsFound || 0);
      },
      error: () => {
        this.indeedSearching.set(false);
        this.indeedSearchDone.set(true);
      }
    });
  }

  getSearchStatusClass(searching: boolean, jobsFound: number): string {
    if (searching) return 'naukri-status searching';
    if (jobsFound > 0) return 'naukri-status found';
    return 'naukri-status done';
  }

  totalJobsFound(): number {
    return this.naukriJobsFound() + this.linkedinJobsFound() + this.indeedJobsFound();
  }

  resetUpload() {
    this.selectedFile.set(null);
    this.uploadSuccess.set(false);
    this.parsedUser.set(null);
    this.naukriSearching.set(false);
    this.naukriSearchDone.set(false);
    this.naukriJobsFound.set(0);

    this.linkedinSearching.set(false);
    this.linkedinSearchDone.set(false);
    this.linkedinJobsFound.set(0);

    this.indeedSearching.set(false);
    this.indeedSearchDone.set(false);
    this.indeedJobsFound.set(0);
  }

  clearForNewUpload() { this.selectedFile.set(null); }

  formatFileSize(bytes: number): string {
    return bytes > 1024 * 1024 ? `${(bytes / (1024 * 1024)).toFixed(1)}MB` : `${(bytes / 1024).toFixed(0)}KB`;
  }

  getSkillsList(skills?: string): string[] {
    if (!skills) return [];
    return skills.split(',').map(s => s.trim()).filter(s => s.length > 0);
  }

  logout() { this.authService.logout(); }
}
