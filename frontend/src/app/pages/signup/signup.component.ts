import { Component, ChangeDetectionStrategy, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
    selector: 'app-signup',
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
          <p class="brand-tagline">Set it once, apply everywhere — automatically</p>

          <div class="features-list">
            <div class="feature-item">
              <span class="feature-check">✅</span>
              <span>AI parses your resume instantly</span>
            </div>
            <div class="feature-item">
              <span class="feature-check">✅</span>
              <span>Jobs matched from 5+ platforms</span>
            </div>
            <div class="feature-item">
              <span class="feature-check">✅</span>
              <span>Auto-apply to 50+ jobs per day</span>
            </div>
            <div class="feature-item">
              <span class="feature-check">✅</span>
              <span>AI-generated cover letters</span>
            </div>
            <div class="feature-item">
              <span class="feature-check">✅</span>
              <span>Real-time application tracking</span>
            </div>
          </div>
        </div>
      </div>

      <div class="auth-right">
        <div class="auth-form-container">
          <div class="auth-header">
            <h2>Create your account</h2>
            <p>Start automating your job search today — free</p>
          </div>

          <form [formGroup]="signupForm" (ngSubmit)="onSubmit()" class="auth-form">
            @if (errorMessage()) {
              <div class="alert alert-error">⚠️ {{ errorMessage() }}</div>
            }
            @if (successMessage()) {
              <div class="alert alert-success">✅ {{ successMessage() }}</div>
            }

            <div class="form-row">
              <div class="form-group">
                <label class="form-label">Full Name</label>
                <input type="text" id="signup-name" formControlName="name"
                  class="form-control" placeholder="Rahul Kumar">
              </div>
              <div class="form-group">
                <label class="form-label">Phone (Optional)</label>
                <input type="tel" id="signup-phone" formControlName="phoneNumber"
                  class="form-control" placeholder="+91 9876543210">
              </div>
            </div>

            <div class="form-group">
              <label class="form-label">Email Address</label>
              <input type="email" id="signup-email" formControlName="email"
                class="form-control" placeholder="you@example.com">
              @if (signupForm.get('email')?.invalid && signupForm.get('email')?.touched) {
                <span class="field-error">Please enter a valid email</span>
              }
            </div>

            <div class="form-group">
              <label class="form-label">Location (Optional)</label>
              <input type="text" id="signup-location" formControlName="location"
                class="form-control" placeholder="Bangalore, India">
            </div>

            <div class="form-group">
              <label class="form-label">Password</label>
              <input type="password" id="signup-password" formControlName="password"
                class="form-control" placeholder="Min 8 characters">
              @if (signupForm.get('password')?.invalid && signupForm.get('password')?.touched) {
                <span class="field-error">Password must be at least 8 characters</span>
              }
            </div>

            <button type="submit" class="btn btn-primary w-full" id="signup-submit"
              [disabled]="isLoading() || signupForm.invalid">
              @if (isLoading()) {
                <span class="spinner" style="width:18px;height:18px;border-width:2px"></span>
                Creating account...
              } @else {
                🚀 Create Free Account
              }
            </button>

            <p class="terms-text">
              By signing up, you agree to our <a href="#">Terms of Service</a> and <a href="#">Privacy Policy</a>.
            </p>
          </form>

          <div class="auth-footer">
            <p>Already have an account? <a routerLink="/login">Sign in →</a></p>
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
      background: linear-gradient(135deg, rgba(0,212,170,0.1) 0%, rgba(108,99,255,0.2) 100%);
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

    .features-list { display: flex; flex-direction: column; gap: 16px; }

    .feature-item {
      display: flex;
      align-items: center;
      gap: 12px;
      font-size: 16px;
      color: #C0C3E0;
    }

    .feature-check { font-size: 18px; }

    .auth-right {
      width: 520px;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 60px 40px;
      overflow-y: auto;
    }

    .auth-form-container { width: 100%; max-width: 440px; }

    .auth-header { margin-bottom: 32px; }
    .auth-header h2 { font-size: 32px; margin-bottom: 8px; }
    .auth-header p { color: #A0A3C4; }

    .auth-form { display: flex; flex-direction: column; gap: 4px; }

    .form-row {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 16px;
    }

    .alert {
      padding: 14px 18px;
      border-radius: 10px;
      font-size: 14px;
      margin-bottom: 16px;
    }

    .alert-error { background: rgba(255,107,107,0.1); border: 1px solid rgba(255,107,107,0.3); color: #FF9999; }
    .alert-success { background: rgba(0,212,170,0.1); border: 1px solid rgba(0,212,170,0.3); color: #00D4AA; }

    .field-error { color: #FF6B6B; font-size: 12px; margin-top: 4px; }

    .w-full { width: 100%; justify-content: center; margin-top: 12px; }

    .terms-text {
      text-align: center;
      font-size: 12px;
      color: #5A5D7A;
      margin-top: 12px;
    }
    .terms-text a { color: #8B85FF; }

    .auth-footer {
      text-align: center;
      margin-top: 28px;
      color: #A0A3C4;
      font-size: 14px;
    }

    @media (max-width: 768px) {
      .auth-left { display: none; }
      .auth-right { width: 100%; }
      .form-row { grid-template-columns: 1fr; }
    }
  `]
})
export class SignupComponent {
    signupForm: FormGroup;
    isLoading = signal(false);
    errorMessage = signal('');
    successMessage = signal('');

    constructor(private fb: FormBuilder, private authService: AuthService, private router: Router) {
        this.signupForm = this.fb.group({
            name: ['', [Validators.required, Validators.minLength(2)]],
            email: ['', [Validators.required, Validators.email]],
            password: ['', [Validators.required, Validators.minLength(8)]],
            phoneNumber: [''],
            location: ['']
        });
    }

    onSubmit() {
        if (this.signupForm.invalid) return;
        this.isLoading.set(true);
        this.errorMessage.set('');

        this.authService.register(this.signupForm.value).subscribe({
            next: () => {
                this.isLoading.set(false);
                this.router.navigate(['/resume']);
            },
            error: (err) => {
                this.isLoading.set(false);
                this.errorMessage.set(err?.error?.message || 'Registration failed. Please try again.');
            }
        });
    }
}
