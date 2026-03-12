import { Component, ChangeDetectionStrategy, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
    selector: 'app-login',
    standalone: true,
    imports: [CommonModule, ReactiveFormsModule, RouterLink],
    changeDetection: ChangeDetectionStrategy.OnPush,
    template: `
    <div class="auth-page">
      <div class="auth-left">
        <div class="auth-branding">
          <a routerLink="/" class="brand-link">
            <h1 class="brand-logo gradient-text">⚡ AutoApply AI</h1>
          </a>
          <p class="brand-tagline">Your AI-powered job application engine</p>

          <div class="testimonial-card glass-card">
            <p>"AutoApply AI got me 12 interviews in 2 weeks. I just uploaded my resume and it handled everything!"</p>
            <div class="testimonial-author">
              <div class="author-avatar">RK</div>
              <div>
                <strong>Rahul Kumar</strong><br>
                <small>Senior Developer at Google</small>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="auth-right">
        <div class="auth-form-container">
          <div class="auth-header">
            <h2>Welcome back</h2>
            <p>Sign in to continue automating your job search</p>
          </div>

          <form [formGroup]="loginForm" (ngSubmit)="onSubmit()" class="auth-form">
            @if (errorMessage()) {
              <div class="alert alert-error">
                <span>⚠️ {{ errorMessage() }}</span>
              </div>
            }

            <div class="form-group">
              <label class="form-label">Email Address</label>
              <input
                type="email"
                id="login-email"
                formControlName="email"
                class="form-control"
                placeholder="you@example.com">
              @if (loginForm.get('email')?.invalid && loginForm.get('email')?.touched) {
                <span class="field-error">Please enter a valid email</span>
              }
            </div>

            <div class="form-group">
              <label class="form-label">Password</label>
              <div class="input-with-toggle">
                <input
                  [type]="showPassword() ? 'text' : 'password'"
                  id="login-password"
                  formControlName="password"
                  class="form-control"
                  placeholder="Your password">
                <button type="button" class="toggle-btn" (click)="togglePassword()">
                  {{ showPassword() ? '👁️' : '👁️‍🗨️' }}
                </button>
              </div>
            </div>

            <button
              type="submit"
              class="btn btn-primary w-full"
              id="login-submit"
              [disabled]="isLoading() || loginForm.invalid">
              @if (isLoading()) {
                <span class="spinner" style="width:18px;height:18px;border-width:2px"></span>
                Signing in...
              } @else {
                🔐 Sign In
              }
            </button>
          </form>

          <div class="auth-footer">
            <p>Don't have an account? <a routerLink="/signup">Create one free →</a></p>
          </div>
        </div>
      </div>
    </div>
  `,
    styles: [`
    .auth-page {
      display: flex;
      min-height: 100vh;
      background: #0A0D1A;
    }

    .auth-left {
      flex: 1;
      background: linear-gradient(135deg, rgba(108,99,255,0.2) 0%, rgba(0,212,170,0.1) 100%);
      border-right: 1px solid rgba(255,255,255,0.06);
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 60px;
    }

    .auth-branding { max-width: 420px; }

    .brand-link { text-decoration: none; }
    .brand-logo { font-size: 32px; margin-bottom: 12px; display: block; }
    .brand-tagline { color: #A0A3C4; font-size: 16px; margin-bottom: 48px; }

    .testimonial-card {
      padding: 28px;
      margin-top: 24px;
    }

    .testimonial-card p {
      color: #C0C3E0;
      font-size: 16px;
      line-height: 1.7;
      font-style: italic;
      margin-bottom: 20px;
    }

    .testimonial-author {
      display: flex;
      align-items: center;
      gap: 12px;
    }

    .author-avatar {
      width: 44px;
      height: 44px;
      border-radius: 50%;
      background: linear-gradient(135deg, #6C63FF, #00D4AA);
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 700;
      font-size: 14px;
      color: white;
    }

    .auth-right {
      width: 500px;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 60px 40px;
    }

    .auth-form-container { width: 100%; max-width: 400px; }

    .auth-header {
      margin-bottom: 36px;
    }

    .auth-header h2 {
      font-size: 32px;
      margin-bottom: 8px;
    }

    .auth-header p {
      color: #A0A3C4;
    }

    .auth-form { display: flex; flex-direction: column; gap: 4px; }

    .alert {
      padding: 14px 18px;
      border-radius: 10px;
      font-size: 14px;
      margin-bottom: 16px;
    }

    .alert-error {
      background: rgba(255, 107, 107, 0.1);
      border: 1px solid rgba(255, 107, 107, 0.3);
      color: #FF9999;
    }

    .field-error {
      color: #FF6B6B;
      font-size: 12px;
      margin-top: 4px;
    }

    .input-with-toggle {
      position: relative;
    }

    .input-with-toggle .form-control {
      width: 100%;
      padding-right: 50px;
    }

    .toggle-btn {
      position: absolute;
      right: 12px;
      top: 50%;
      transform: translateY(-50%);
      background: none;
      border: none;
      cursor: pointer;
      font-size: 16px;
      padding: 0;
    }

    .w-full { width: 100%; justify-content: center; margin-top: 12px; }

    .auth-footer {
      text-align: center;
      margin-top: 28px;
      color: #A0A3C4;
      font-size: 14px;
    }

    @media (max-width: 768px) {
      .auth-left { display: none; }
      .auth-right { width: 100%; }
    }
  `]
})
export class LoginComponent {
    loginForm: FormGroup;
    isLoading = signal(false);
    errorMessage = signal('');
    showPassword = signal(false);

    constructor(private fb: FormBuilder, private authService: AuthService, private router: Router) {
        this.loginForm = this.fb.group({
            email: ['', [Validators.required, Validators.email]],
            password: ['', [Validators.required, Validators.minLength(6)]]
        });
    }

    togglePassword() {
        this.showPassword.set(!this.showPassword());
    }

    onSubmit() {
        if (this.loginForm.invalid) return;
        this.isLoading.set(true);
        this.errorMessage.set('');

        this.authService.login(this.loginForm.value).subscribe({
            next: () => {
                this.isLoading.set(false);
                this.router.navigate(['/dashboard']);
            },
            error: (err) => {
                this.isLoading.set(false);
                this.errorMessage.set(err?.error?.message || 'Invalid email or password');
            }
        });
    }
}
