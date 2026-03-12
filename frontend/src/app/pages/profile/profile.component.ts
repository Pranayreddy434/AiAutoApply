import { Component, OnInit, signal, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { FormBuilder, FormGroup, ReactiveFormsModule, FormControl } from '@angular/forms';
import { UserService } from '../../services/user.service';
import { AuthService } from '../../services/auth.service';
import { User } from '../../models/models';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [CommonModule, RouterLink, ReactiveFormsModule],
  template: `
    <div class="page-wrapper">
      <nav class="sidebar">
        <div class="sidebar-logo gradient-text">⚡ AutoApply AI</div>
        <a routerLink="/dashboard" class="nav-item" id="nav-dashboard"><span class="nav-icon">📊</span> Dashboard</a>
        <a routerLink="/jobs" class="nav-item" id="nav-jobs"><span class="nav-icon">💼</span> Job Matches</a>
        <a routerLink="/resume" class="nav-item" id="nav-resume"><span class="nav-icon">📄</span> Resume</a>
        <a routerLink="/applications" class="nav-item" id="nav-applications"><span class="nav-icon">📋</span> Applications</a>
        <a routerLink="/connect-platforms" class="nav-item"><span class="nav-icon">🔌</span> Connect Platforms</a>
        <a routerLink="/job-preferences" class="nav-item"><span class="nav-icon">⚙️</span> Search Preferences</a>
        <a routerLink="/profile" class="nav-item active" id="nav-profile"><span class="nav-icon">👤</span> Profile</a>
        <div class="sidebar-bottom">
          <button class="nav-item logout-btn" (click)="logout()"><span class="nav-icon">🚪</span> Logout</button>
        </div>
      </nav>

      <main class="main-content" style="margin-left: 260px;">
        <div class="page-header">
          <h1>My Profile</h1>
          <p style="color:#A0A3C4">Manage your personal information and basic settings</p>
        </div>

        <div class="profile-grid">
          <!-- Profile Info -->
          <div class="glass-card profile-card">
            <div class="avatar-section">
              <div class="avatar-large">{{ getInitials() }}</div>
              <div>
                <h2>{{ profileForm.get('name')?.value || 'Your Name' }}</h2>
                <p style="color:#A0A3C4">{{ user()?.email }}</p>
                @if (user()?.location) {
                  <p style="color:#A0A3C4;font-size:13px;">📍 {{ user()?.location }}</p>
                }
              </div>
            </div>

            @if (saveSuccess()) {
              <div class="alert alert-success">✅ Profile updated successfully!</div>
            }

            <form [formGroup]="profileForm" (ngSubmit)="saveProfile()" class="profile-form">
              <div class="form-row">
                <div class="form-group">
                  <label class="form-label">Full Name</label>
                  <input type="text" formControlName="name" class="form-control" id="profile-name">
                </div>
                <div class="form-group">
                  <label class="form-label">Phone Number</label>
                  <input type="tel" formControlName="phoneNumber" class="form-control" id="profile-phone">
                </div>
              </div>

              <div class="form-group">
                <label class="form-label">Location</label>
                <input type="text" formControlName="location" class="form-control" id="profile-location" placeholder="City, Country">
              </div>

              <div class="form-row">
                <div class="form-group">
                  <label class="form-label">LinkedIn URL (Public Profile)</label>
                  <input type="url" formControlName="linkedinUrl" class="form-control" id="profile-linkedin" placeholder="https://linkedin.com/in/...">
                </div>
                <div class="form-group">
                  <label class="form-label">GitHub URL</label>
                  <input type="url" formControlName="githubUrl" class="form-control" id="profile-github" placeholder="https://github.com/...">
                </div>
              </div>

              <div class="form-group">
                <label class="form-label">Portfolio URL</label>
                <input type="url" formControlName="portfolioUrl" class="form-control" id="profile-portfolio" placeholder="https://yoursite.com">
              </div>

              <button type="submit" class="btn btn-primary" id="save-profile-btn" [disabled]="isSaving()">
                @if (isSaving()) {
                  <span class="spinner" style="width:16px;height:16px;border-width:2px"></span>
                  Saving...
                } @else {
                  💾 Save Profile
                }
              </button>
            </form>
          </div>

          <!-- Right column -->
          <div class="settings-column">
            
            <div class="glass-card platform-summary-card">
              <h3 class="section-title">🔌 Connected Platforms</h3>
              <p style="color:#A0A3C4; font-size:13px; margin-bottom:15px;">Monitor your active job portal connections</p>
              
              <div class="status-list">
                <div class="status-item">
                  <span class="p-icon linkedin">in</span>
                  <span>LinkedIn</span>
                  <span class="p-status" [class.on]="user()?.linkedinConnected">
                    {{ user()?.linkedinConnected ? 'Connected ✅' : 'Not Linked' }}
                  </span>
                </div>
                <div class="status-item">
                  <span class="p-icon naukri">N</span>
                  <span>Naukri</span>
                  <span class="p-status" [class.on]="user()?.naukriConnected">
                    {{ user()?.naukriConnected ? 'Connected ✅' : 'Not Linked' }}
                  </span>
                </div>
                <div class="status-item">
                  <span class="p-icon indeed">I</span>
                  <span>Indeed</span>
                  <span class="p-status" [class.on]="user()?.indeedConnected">
                    {{ user()?.indeedConnected ? 'Connected ✅' : 'Not Linked' }}
                  </span>
                </div>
              </div>
              
              <a routerLink="/connect-platforms" class="btn btn-secondary btn-sm w-full" style="margin-top:20px; text-align:center;">
                Manage Connections →
              </a>
            </div>

            <div class="glass-card settings-card">
              <h3 class="section-title">🤖 Auto-Apply Quick Settings</h3>

              <div class="setting-row">
                <div class="setting-info">
                  <strong>Enable Auto-Apply</strong>
                  <p>Automatically apply to matched jobs</p>
                </div>
                <label class="toggle" id="auto-apply-toggle">
                  <input type="checkbox" [formControl]="autoApplyControl" (change)="saveAutoApplySettings()">
                  <span class="toggle-slider"></span>
                </label>
              </div>

              <a routerLink="/job-preferences" class="btn btn-secondary btn-sm w-full" style="margin-top:15px; text-align:center;">
                Detailed Preferences →
              </a>
            </div>

            <!-- Skills Summary -->
            @if (user()?.skills) {
              <div class="glass-card skills-card">
                <div class="d-flex justify-between align-center mb-3">
                  <h3 class="section-title" style="margin-bottom:0">💡 Your Skills</h3>
                  <a routerLink="/resume" class="btn btn-secondary btn-sm">Update</a>
                </div>
                <div class="skills-wrapper">
                  @for (skill of getSkillsList(user()?.skills); track skill) {
                    <span class="skill-tag">{{ skill }}</span>
                  }
                </div>
              </div>
            }

            <!-- Account Info -->
            <div class="glass-card account-card">
              <h3 class="section-title">⚙️ Account Info</h3>
              <div class="info-row">
                <span>Member since</span>
                <strong>{{ user()?.createdAt | date:'MMM yyyy' }}</strong>
              </div>
              <div class="info-row">
                <span>Account type</span>
                <strong>{{ user()?.role }}</strong>
              </div>
            </div>
          </div>
        </div>
      </main>
    </div>
  `,
  styles: [`
    .page-header { margin-bottom: 28px; }
    .page-header h1 { font-size: 28px; margin-bottom: 4px; }

    .profile-grid {
      display: grid;
      grid-template-columns: 1.4fr 1fr;
      gap: 24px;
      align-items: start;
    }

    .profile-card { padding: 32px; }

    .avatar-section {
      display: flex;
      align-items: center;
      gap: 20px;
      margin-bottom: 32px;
    }

    .avatar-large {
      width: 80px;
      height: 80px;
      border-radius: 50%;
      background: linear-gradient(135deg, #6C63FF, #00D4AA);
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 28px;
      font-weight: 800;
      color: white;
      flex-shrink: 0;
    }

    .avatar-section h2 { font-size: 24px; margin-bottom: 4px; }

    .alert {
      padding: 14px;
      border-radius: 10px;
      font-size: 14px;
      margin-bottom: 20px;
    }
    .alert-success { background: rgba(0,212,170,0.1); border: 1px solid rgba(0,212,170,0.3); color: #00D4AA; }
    
    .profile-form { display: flex; flex-direction: column; gap: 4px; }

    .form-row {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 16px;
    }

    .settings-column { display: flex; flex-direction: column; gap: 20px; }

    .platform-summary-card { padding: 24px; }
    .status-list { display: flex; flex-direction: column; gap: 12px; }
    .status-item { 
      display: flex; 
      align-items: center; 
      gap: 12px; 
      padding: 10px; 
      background: rgba(255,255,255,0.03); 
      border-radius: 10px;
    }
    .p-icon { width: 28px; height: 28px; border-radius: 6px; display: flex; align-items: center; justify-content: center; font-size: 14px; color: white; font-weight: bold; }
    .linkedin { background: #0A66C2; }
    .naukri { background: #FF4040; }
    .indeed { background: #2164f4; }
    .p-status { margin-left: auto; font-size: 13px; color: #A0A3C4; }
    .p-status.on { color: #00D4AA; font-weight: 600; }

    .settings-card { padding: 24px; }
    .section-title { font-size: 18px; margin-bottom: 12px; }

    .setting-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
    }

    .setting-info strong { display: block; margin-bottom: 4px; }
    .setting-info p { color: #A0A3C4; font-size: 13px; }

    .toggle {
      position: relative;
      display: inline-block;
      width: 52px;
      height: 28px;
      cursor: pointer;
    }

    .toggle input { opacity: 0; width: 0; height: 0; }

    .toggle-slider {
      position: absolute;
      inset: 0;
      background: rgba(255,255,255,0.1);
      border-radius: 28px;
      transition: 0.3s;
    }

    .toggle-slider::before {
      content: '';
      position: absolute;
      height: 20px;
      width: 20px;
      left: 4px;
      bottom: 4px;
      background: white;
      border-radius: 50%;
      transition: 0.3s;
    }

    .toggle input:checked + .toggle-slider { background: #6C63FF; }
    .toggle input:checked + .toggle-slider::before { transform: translateX(24px); }

    .skills-card { padding: 24px; }
    .skills-wrapper { display: flex; flex-wrap: wrap; gap: 8px; }

    .skill-tag {
      background: rgba(108, 99, 255, 0.1);
      border: 1px solid rgba(108, 99, 255, 0.2);
      color: #8B85FF;
      padding: 4px 12px;
      border-radius: 6px;
      font-size: 13px;
    }

    .account-card { padding: 24px; }

    .info-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 12px 0;
      border-bottom: 1px solid rgba(255,255,255,0.04);
      font-size: 14px;
    }

    .info-row:last-child { border-bottom: none; }
    .info-row span { color: #A0A3C4; }

    .w-full { width: 100%; }

    .sidebar-bottom { margin-top: auto; }
    .logout-btn { width: 100%; border: none; background: none; cursor: pointer; color: #A0A3C4; }
    .logout-btn:hover { background: rgba(255,107,107,0.1); color: #FF6B6B; }

    @media (max-width: 1024px) {
      .profile-grid { grid-template-columns: 1fr; }
      .form-row { grid-template-columns: 1fr; }
    }
  `]
})
export class ProfileComponent implements OnInit {
  private userService = inject(UserService);
  private authService = inject(AuthService);
  private fb = inject(FormBuilder);

  user = this.authService.currentUser;
  isSaving = signal(false);
  saveSuccess = signal(false);

  profileForm!: FormGroup;
  autoApplyControl = this.fb.control(false);
  dailyLimitControl = this.fb.control('10');

  ngOnInit() {
    const u = this.user();
    this.profileForm = this.fb.group({
      name: [u?.name || ''],
      phoneNumber: [u?.phoneNumber || ''],
      location: [u?.location || ''],
      linkedinUrl: [u?.linkedinUrl || ''],
      githubUrl: [u?.githubUrl || ''],
      portfolioUrl: [u?.portfolioUrl || ''],
    });
    this.autoApplyControl.setValue(u?.autoApplyEnabled || false);
    this.dailyLimitControl.setValue(String(u?.dailyApplyLimit || 10));
  }

  saveProfile() {
    this.isSaving.set(true);
    this.userService.updateProfile(this.profileForm.value).subscribe({
      next: (user) => {
        this.isSaving.set(false);
        this.saveSuccess.set(true);
        this.authService.updateStoredUser(user);
        setTimeout(() => this.saveSuccess.set(false), 3000);
      },
      error: () => this.isSaving.set(false)
    });
  }

  saveAutoApplySettings() {
    this.userService.updateProfile({
      autoApplyEnabled: this.autoApplyControl.value ?? false,
      dailyApplyLimit: parseInt(this.dailyLimitControl.value ?? '10')
    }).subscribe({ next: (u) => this.authService.updateStoredUser(u) });
  }

  getInitials() {
    return this.user()?.name?.split(' ').map(n => n[0]).join('') || 'U';
  }

  getSkillsList(skills: string | undefined): string[] {
    return skills ? skills.split(',').map(s => s.trim()) : [];
  }

  logout() { this.authService.logout(); }
}
