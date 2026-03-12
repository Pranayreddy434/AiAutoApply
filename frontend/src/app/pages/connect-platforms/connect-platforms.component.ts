import { Component, OnInit, signal, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { PlatformService, PlatformAccount } from '../../services/platform.service';
import { AuthService } from '../../services/auth.service';
import { UserService } from '../../services/user.service';
import { User } from '../../models/models';

@Component({
  selector: 'app-connect-platforms',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="page-wrapper">
      <!-- Sidebar -->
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
        <a routerLink="/connect-platforms" class="nav-item active">
          <span class="nav-icon">🔌</span> Connect Platforms
        </a>
        <a routerLink="/job-preferences" class="nav-item">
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

      <!-- Main Content -->
      <main class="main-content" style="margin-left: 260px;">
        <div class="header">
          <h1>Connect Platforms</h1>
          <p class="text-secondary">Manage your job portal credentials securely for automation.</p>
        </div>

        <div class="platforms-grid">
          <!-- LinkedIn -->
          <div class="platform-card glass-card">
            <div class="platform-header">
              <span class="platform-icon linkedin">in</span>
              <div>
                <h3>LinkedIn</h3>
                <p class="platform-desc">Auto-Apply to Easy Apply jobs</p>
              </div>
              <span class="status-badge" [class.connected]="isSynced('LINKEDIN')">
                {{ isSynced('LINKEDIN') ? 'Connected' : 'Not Connected' }}
              </span>
            </div>

            @if (!isSynced('LINKEDIN')) {
              <div class="connect-form">
                <input type="email" [(ngModel)]="linkedin.username" placeholder="LinkedIn Email" class="form-control" [disabled]="isConnecting() === 'LINKEDIN'">
                <input type="password" [(ngModel)]="linkedin.password" placeholder="LinkedIn Password" class="form-control" [disabled]="isConnecting() === 'LINKEDIN'">
                
                @if (errorMsg() && isConnecting() === 'LINKEDIN_ERROR') {
                   <div class="error-text">❌ {{ errorMsg() }}</div>
                }

                <button class="btn btn-primary" (click)="connect('LINKEDIN')" [disabled]="isConnecting() === 'LINKEDIN'">
                  @if (isConnecting() === 'LINKEDIN') {
                    <span class="spinner-sm"></span> Validating...
                  } @else {
                    Connect Account
                  }
                </button>
              </div>
            } @else {
              <div class="account-info">
                <p>Username: <strong>{{ getAccount('LINKEDIN')?.username }}</strong></p>
                <p>Status: <span class="text-success">Active & Ready ✅</span></p>
                <div class="actions">
                  <button class="btn btn-secondary btn-sm" (click)="reconnect('LINKEDIN')">Update Credentials</button>
                  <button class="btn btn-danger btn-sm" (click)="disconnect('LINKEDIN')">Disconnect</button>
                </div>
              </div>
            }
          </div>

          <!-- Naukri -->
          <div class="platform-card glass-card">
            <div class="platform-header">
              <span class="platform-icon naukri">N</span>
              <div>
                <h3>Naukri</h3>
                <p class="platform-desc">Auto-Apply to Naukri job listings</p>
              </div>
              <span class="status-badge" [class.connected]="isSynced('NAUKRI')">
                {{ isSynced('NAUKRI') ? 'Active' : 'Not Linked' }}
              </span>
            </div>

            @if (!isSynced('NAUKRI')) {
              <div class="connect-form">
                <input type="email" [(ngModel)]="naukri.username" placeholder="Naukri Email" class="form-control" [disabled]="isConnecting() === 'NAUKRI'">
                <input type="password" [(ngModel)]="naukri.password" placeholder="Naukri Password" class="form-control" [disabled]="isConnecting() === 'NAUKRI'">
                
                @if (errorMsg() && isConnecting() === 'NAUKRI_ERROR') {
                   <div class="error-text">❌ {{ errorMsg() }}</div>
                }

                <button class="btn btn-primary" (click)="connect('NAUKRI')" [disabled]="isConnecting() === 'NAUKRI'">
                  @if (isConnecting() === 'NAUKRI') {
                    <span class="spinner-sm"></span> Validating...
                  } @else {
                    Connect Account
                  }
                </button>
              </div>
            } @else {
              <div class="account-info">
                <p>Username: <strong>{{ getAccount('NAUKRI')?.username }}</strong></p>
                <p>Status: <span class="text-success">Active & Ready ✅</span></p>
                <div class="actions">
                  <button class="btn btn-secondary btn-sm" (click)="reconnect('NAUKRI')">Update Credentials</button>
                  <button class="btn btn-danger btn-sm" (click)="disconnect('NAUKRI')">Disconnect</button>
                </div>
              </div>
            }
          </div>

          <!-- Indeed -->
          <div class="platform-card glass-card">
            <div class="platform-header">
              <span class="platform-icon indeed">I</span>
              <div>
                <h3>Indeed</h3>
                <p class="platform-desc">Integrated job searching and application</p>
              </div>
              <span class="status-badge" [class.connected]="isSynced('INDEED')">
                {{ isSynced('INDEED') ? 'Active' : 'Not Linked' }}
              </span>
            </div>

            @if (!isSynced('INDEED')) {
              <div class="connect-form">
                <input type="email" [(ngModel)]="indeed.username" placeholder="Indeed Email" class="form-control" [disabled]="isConnecting() === 'INDEED'">
                <input type="password" [(ngModel)]="indeed.password" placeholder="Indeed Password" class="form-control" [disabled]="isConnecting() === 'INDEED'">
                
                @if (errorMsg() && isConnecting() === 'INDEED_ERROR') {
                   <div class="error-text">❌ {{ errorMsg() }}</div>
                }

                <button class="btn btn-primary" (click)="connect('INDEED')" [disabled]="isConnecting() === 'INDEED'">
                  @if (isConnecting() === 'INDEED') {
                    <span class="spinner-sm"></span> Validating...
                  } @else {
                    Connect Account
                  }
                </button>
              </div>
            } @else {
              <div class="account-info">
                <p>Username: <strong>{{ getAccount('INDEED')?.username }}</strong></p>
                <p>Status: <span class="text-success">Active & Ready ✅</span></p>
                <div class="actions">
                  <button class="btn btn-secondary btn-sm" (click)="reconnect('INDEED')">Update Credentials</button>
                  <button class="btn btn-danger btn-sm" (click)="disconnect('INDEED')">Disconnect</button>
                </div>
              </div>
            }
          </div>
        </div>

        <div class="automation-notice glass-card">
          <div class="notice-icon">🤖</div>
          <div class="notice-text">
            <h4>How it works</h4>
            <p>Once you connect a platform, our AI bot uses your credentials to search for relevant jobs and auto-apply on your behalf. We use human-like delays to ensure your account security.</p>
            <a routerLink="/job-preferences" class="btn btn-secondary btn-sm">Configure Preferences →</a>
          </div>
        </div>
      </main>
    </div>
  `,
  styles: [`
    .page-wrapper { display: flex; min-height: 100vh; }
    .main-content { flex: 1; padding: 40px; color: #F0F0FF; }
    .header { margin-bottom: 40px; }
    .header h1 { font-size: 32px; margin-bottom: 8px; }
    .text-secondary { color: #A0A3C4; }

    .platforms-grid { 
      display: grid; 
      grid-template-columns: repeat(auto-fit, minmax(350px, 1fr)); 
      gap: 30px; 
      margin-bottom: 30px;
    }
    
    .platform-card { padding: 30px; border-radius: 16px; border: 1px solid rgba(255,255,255,0.05); }
    
    .platform-header { display: flex; align-items: flex-start; gap: 15px; margin-bottom: 25px; }
    .platform-desc { font-size: 13px; color: #A0A3C4; margin: 2px 0 0; }
    
    .platform-icon { 
      width: 48px; height: 48px; border-radius: 12px; 
      display: flex; align-items: center; justify-content: center; 
      font-weight: 800; font-size: 24px; color: white; flex-shrink: 0;
    }
    .linkedin { background: linear-gradient(135deg, #0A66C2, #408FFB); }
    .naukri { background: linear-gradient(135deg, #FF4040, #FF6B6B); }
    .indeed { background: linear-gradient(135deg, #2164f4, #5a8efb); }
    
    .status-badge { margin-left: auto; font-size: 12px; padding: 4px 10px; border-radius: 20px; background: rgba(255,255,255,0.05); }
    .status-badge.connected { background: rgba(0,212,170,0.15); color: #00D4AA; border: 1px solid rgba(0,212,170,0.3); }
    
    .connect-form { display: flex; flex-direction: column; gap: 15px; margin-top: 10px; }
    .account-info { color: #A0A3C4; margin-top: 5px; }
    .account-info p { margin-bottom: 12px; font-size: 14px; }
    .text-success { color: #00D4AA; font-weight: 600; }
    
    .actions { display: flex; gap: 12px; margin-top: 20px; }
    
    .automation-notice {
      display: flex;
      gap: 20px;
      padding: 30px;
      background: rgba(108, 99, 255, 0.08);
      border-radius: 16px;
      border: 1px solid rgba(108, 99, 255, 0.2);
    }
    .notice-icon { font-size: 32px; }
    .notice-text h4 { margin-bottom: 8px; color: #8B85FF; }
    .notice-text p { font-size: 14px; color: #A0A3C4; margin-bottom: 15px; line-height: 1.5; }

    .btn-danger { background: rgba(255,107,107,0.1); color: #FF6B6B; border: 1px solid rgba(255,107,107,0.3); }
    .sidebar-bottom { margin-top: auto; }
    .logout-btn { width: 100%; border: none; background: none; cursor: pointer; color: #A0A3C4; font-weight: 600; }
    .logout-btn:hover { background: rgba(255,107,107,0.1); color: #FF6B6B; }

    .error-text { color: #ff6b6b; font-size: 13px; margin-bottom: 5px; }
    
    .spinner-sm {
      display: inline-block;
      width: 14px;
      height: 14px;
      border: 2px solid rgba(255,255,255,0.3);
      border-top-color: white;
      border-radius: 50%;
      animation: spin 0.8s linear infinite;
      margin-right: 8px;
      vertical-align: middle;
    }
    @keyframes spin { to { transform: rotate(360deg); } }
  `]
})
export class ConnectPlatformsComponent implements OnInit {
  private platformService = inject(PlatformService);
  private authService = inject(AuthService);
  private userService = inject(UserService);
  accounts = signal<PlatformAccount[]>([]);
  isConnecting = signal<string | null>(null);
  errorMsg = signal<string | null>(null);

  linkedin = { username: '', password: '' };
  naukri = { username: '', password: '' };
  indeed = { username: '', password: '' };

  ngOnInit() {
    this.loadAccounts();
  }

  loadAccounts() {
    this.platformService.getAccounts().subscribe(accs => this.accounts.set(accs));
  }

  isSynced(platform: string) {
    return this.accounts().some(a => a.platformName === platform);
  }

  getAccount(platform: string) {
    return this.accounts().find(a => a.platformName === platform);
  }

  reconnect(platform: string) {
    // Just toggle the view to show the form for that platform
    this.accounts.update(accs => accs.filter(a => a.platformName !== platform));
  }

  connect(platform: string) {
    let creds;
    if (platform === 'LINKEDIN') creds = this.linkedin;
    else if (platform === 'NAUKRI') creds = this.naukri;
    else creds = this.indeed;

    if (!creds.username || !creds.password) return;

    this.isConnecting.set(platform);
    this.errorMsg.set(null);

    this.platformService.connect(platform, creds.username, creds.password).subscribe({
      next: () => {
        this.loadAccounts();
        this.refreshUser();
        this.isConnecting.set(null);
        creds.username = '';
        creds.password = '';
      },
      error: (err) => {
        this.isConnecting.set(platform + '_ERROR');
        this.errorMsg.set(err?.error?.message || 'Connection failed. Please check your credentials.');
      }
    });
  }

  disconnect(platform: string) {
    this.platformService.disconnect(platform).subscribe(() => {
      this.loadAccounts();
      this.refreshUser();
    });
  }

  private refreshUser() {
    this.userService.getCurrentUser().subscribe((user: User) => {
      this.authService.updateStoredUser(user);
    });
  }

  logout() {
    this.authService.logout();
  }
}
