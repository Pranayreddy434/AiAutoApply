import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { UserService } from '../../services/user.service';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-job-preferences',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="page-wrapper">
      <nav class="sidebar">
        <div class="sidebar-logo gradient-text">⚡ AutoApply AI</div>

        <a routerLink="/dashboard" class="nav-item">
          <span class="nav-icon">📊</span> Dashboard
        </a>
        <a routerLink="/jobs" class="nav-item">
          <span class="nav-icon">💼</span> Job Matches
        </a>
        <a routerLink="/resume" class="nav-item">
          <span class="nav-icon">📄</span> Resume
        </a>
        <a routerLink="/applications" class="nav-item">
          <span class="nav-icon">📋</span> Applications
        </a>
        <a routerLink="/connect-platforms" class="nav-item">
          <span class="nav-icon">🔌</span> Connect Platforms
        </a>
        <a routerLink="/job-preferences" class="nav-item active">
          <span class="nav-icon">⚙️</span> Search Preferences
        </a>
        <a routerLink="/profile" class="nav-item">
          <span class="nav-icon">👤</span> Profile
        </a>

        <div class="sidebar-bottom">
          <button class="nav-item logout-btn" (click)="logout()">
            <span class="nav-icon">🚪</span> Logout
          </button>
        </div>
      </nav>

      <main class="main-content" style="margin-left: 260px;">
        <div class="header">
          <h1>Job Search Preferences</h1>
          <p class="text-secondary">Define what jobs you want the AI to search and apply for automatically.</p>
        </div>

        <div class="preferences-form glass-card">
          <div class="form-section">
            <label class="form-label">Target Job Titles (e.g., "Java Developer, Full Stack Engineer")</label>
            <input type="text" [(ngModel)]="preferences.jobTitles" class="form-control" placeholder="Roles you are looking for">
          </div>

          <div class="form-section">
            <label class="form-label">Target Location (e.g., "Bangalore, Remote")</label>
            <input type="text" [(ngModel)]="preferences.location" class="form-control" placeholder="Where you want to work">
          </div>

          <div class="form-row">
            <div class="form-group">
              <label class="form-label">Years of Experience</label>
              <input type="number" [(ngModel)]="preferences.yearsOfExperience" class="form-control">
            </div>
            <div class="form-group">
              <label class="form-label">Daily Apply Limit</label>
              <input type="number" [(ngModel)]="preferences.dailyApplyLimit" class="form-control">
            </div>
          </div>

          <div class="form-section toggle-section">
            <div class="toggle-info">
              <strong>Enable Auto-Apply Engine</strong>
              <p>If enabled, AI will scan and apply to matching jobs every 2 hours.</p>
            </div>
            <label class="toggle">
              <input type="checkbox" [(ngModel)]="preferences.autoApplyEnabled">
              <span class="toggle-slider"></span>
            </label>
          </div>

          <button class="btn btn-primary" (click)="save()">Save Preferences</button>
        </div>
      </main>
    </div>
  `,
  styles: [`
    .page-wrapper { display: flex; min-height: 100vh; }
    .main-content { flex: 1; padding: 40px; color: #F0F0FF; }
    .header { margin-bottom: 40px; }
    .text-secondary { color: #A0A3C4; }

    .preferences-form { padding: 40px; display: flex; flex-direction: column; gap: 25px; border-radius: 16px; max-width: 800px; }
    
    .form-row { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
    
    .toggle-section { 
      display: flex; 
      align-items: center; 
      justify-content: space-between; 
      padding: 24px; 
      background: rgba(108, 99, 255, 0.08); 
      border-radius: 12px; 
      border: 1px solid rgba(108, 99, 255, 0.2); 
    }
    
    .toggle-info strong { display: block; margin-bottom: 4px; color: #8B85FF; }
    .toggle-info p { margin: 0; font-size: 13px; color: #A0A3C4; }

    /* Toggle switch */
    .toggle { position: relative; display: inline-block; width: 52px; height: 28px; cursor: pointer; }
    .toggle input { opacity: 0; width: 0; height: 0; }
    .toggle-slider { position: absolute; inset: 0; background: rgba(255,255,255,0.1); border-radius: 28px; transition: 0.3s; }
    .toggle-slider::before { content: ''; position: absolute; height: 20px; width: 20px; left: 4px; bottom: 4px; background: white; border-radius: 50%; transition: 0.3s; }
    .toggle input:checked + .toggle-slider { background: #6C63FF; }
    .toggle input:checked + .toggle-slider::before { transform: translateX(24px); }
  `]
})
export class JobPreferencesComponent implements OnInit {
  private userService = inject(UserService);
  private authService = inject(AuthService);

  preferences = {
    jobTitles: '',
    location: '',
    yearsOfExperience: 0,
    dailyApplyLimit: 10,
    autoApplyEnabled: false
  };

  ngOnInit() {
    const user = this.authService.currentUser();
    if (user) {
      this.preferences = {
        jobTitles: user.jobTitles || '',
        location: user.location || '',
        yearsOfExperience: user.yearsOfExperience || 0,
        dailyApplyLimit: user.dailyApplyLimit || 10,
        autoApplyEnabled: user.autoApplyEnabled || false
      };
    }
  }

  save() {
    this.userService.updateProfile(this.preferences).subscribe(() => {
      alert('Preferences saved! 🚀');
    });
  }

  logout() {
    this.authService.logout();
  }
}
