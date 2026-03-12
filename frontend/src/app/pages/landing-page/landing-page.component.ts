import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-landing-page',
  standalone: true,
  imports: [CommonModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="landing">
      <!-- Navigation -->
      <nav class="nav">
        <div class="nav-brand">
          <span class="gradient-text">⚡ AutoApply AI</span>
        </div>
        <div class="nav-links">
          <a href="#features">Features</a>
          <a href="#how-it-works">How It Works</a>
          <a routerLink="/login" class="btn btn-secondary btn-sm">Login</a>
          <a routerLink="/signup" class="btn btn-primary btn-sm">Get Started Free</a>
        </div>
      </nav>

      <!-- Hero Section -->
      <section class="hero">
        <div class="hero-glow"></div>
        <div class="hero-content animate-fade-in">
          <div class="hero-badge">🤖 AI-Powered Automation</div>
          <h1 class="hero-title">
            Land Your Dream Job<br>
            <span class="gradient-text">Autonomously</span>
          </h1>
          <p class="hero-description">
            Upload your resume once. Our AI finds the best matching jobs from LinkedIn, Indeed,
            Naukri & more — then auto-applies for you 24/7.
          </p>
          <div class="hero-actions">
            <a routerLink="/signup" class="btn btn-primary btn-lg">
              🚀 Start Automating Free
            </a>
            <a routerLink="/jobs" class="btn btn-secondary btn-lg">
              🔍 Browse Jobs
            </a>
          </div>
          <div class="hero-stats">
            <div class="stat-item">
              <span class="stat-number">50+</span>
              <span class="stat-label">Jobs Applied Daily</span>
            </div>
            <div class="stat-divider"></div>
            <div class="stat-item">
              <span class="stat-number">85%</span>
              <span class="stat-label">Match Accuracy</span>
            </div>
            <div class="stat-divider"></div>
            <div class="stat-item">
              <span class="stat-number">3x</span>
              <span class="stat-label">More Interviews</span>
            </div>
          </div>
        </div>

        <!-- Floating Cards Preview -->
        <div class="hero-visual">
          <div class="floating-card card-1">
            <div class="card-header">
              <span class="match-badge">🎯 95% Match</span>
            </div>
            <h4>Senior Java Developer</h4>
            <p>TechCorp Solutions • Bangalore</p>
            <span class="status-chip applied">✓ Auto-Applied</span>
          </div>
          <div class="floating-card card-2">
            <div class="card-header">
              <span class="match-badge">🎯 88% Match</span>
            </div>
            <h4>Full Stack Engineer</h4>
            <p>StartupXYZ • Remote</p>
            <span class="status-chip pending">⏳ Pending</span>
          </div>
          <div class="floating-card card-3">
            <span class="notification">📧 Interview Scheduled!</span>
          </div>
        </div>
      </section>

      <!-- Features Section -->
      <section class="features" id="features">
        <h2 class="section-title">Everything You Need to Land That Job</h2>
        <p class="section-subtitle">From resume parsing to auto-applying — we handle it all</p>

        <div class="features-grid">
          <div class="feature-card glass-card">
            <div class="feature-icon">📄</div>
            <h3>Smart Resume Parser</h3>
            <p>Upload PDF or DOCX. AI extracts skills, experience, and job titles automatically using Apache Tika + GPT.</p>
          </div>
          <div class="feature-card glass-card">
            <div class="feature-icon">🔍</div>
            <h3>Multi-Platform Job Search</h3>
            <p>Aggregates jobs from LinkedIn, Indeed, Naukri, Glassdoor, and company career pages in one place.</p>
          </div>
          <div class="feature-card glass-card">
            <div class="feature-icon">🤖</div>
            <h3>AI Match Engine</h3>
            <p>OpenAI/Gemini analyzes your profile against each job description and calculates a precise match score.</p>
          </div>
          <div class="feature-card glass-card">
            <div class="feature-icon">⚡</div>
            <h3>Auto-Apply Bot</h3>
            <p>Playwright browser automation fills forms, uploads resume, and submits applications while you sleep.</p>
          </div>
          <div class="feature-card glass-card">
            <div class="feature-icon">✍️</div>
            <h3>AI Cover Letters</h3>
            <p>Generates a personalized cover letter for each job, tailored to the job description and your experience.</p>
          </div>
          <div class="feature-card glass-card">
            <div class="feature-icon">📊</div>
            <h3>Application Tracker</h3>
            <p>Track every application with status updates: Pending → Applied → Interview → Offer, all in real-time.</p>
          </div>
        </div>
      </section>

      <!-- How It Works -->
      <section class="how-it-works" id="how-it-works">
        <h2 class="section-title">Get Started in 3 Steps</h2>
        <div class="steps-grid">
          <div class="step-card">
            <div class="step-number">01</div>
            <h3>Upload Resume</h3>
            <p>Upload your PDF or DOCX resume. AI extracts your skills, experience, and technologies automatically.</p>
          </div>
          <div class="step-arrow">→</div>
          <div class="step-card">
            <div class="step-number">02</div>
            <h3>Review Matches</h3>
            <p>Browse AI-matched jobs with compatibility scores. Filter by match %, location, salary, and job source.</p>
          </div>
          <div class="step-arrow">→</div>
          <div class="step-card">
            <div class="step-number">03</div>
            <h3>Auto-Apply</h3>
            <p>Click "Auto-Apply" or enable bulk auto-apply. Our bot handles forms, cover letters, and submissions.</p>
          </div>
        </div>
      </section>

      <!-- CTA Section -->
      <section class="cta-section">
        <div class="cta-card glass-card">
          <h2>Ready to Automate Your Job Search?</h2>
          <p>Join thousands of professionals who let AI find and apply to jobs for them.</p>
          <a routerLink="/signup" class="btn btn-primary btn-lg">
            🚀 Create Free Account
          </a>
        </div>
      </section>

      <!-- Footer -->
      <footer class="footer">
        <div class="footer-brand">
          <span class="gradient-text">⚡ AutoApply AI</span>
        </div>
        <p>© 2026 AutoApply AI. All rights reserved.</p>
        <div class="footer-links">
          <a href="#">Privacy Policy</a>
          <a href="#">Terms of Service</a>
          <a href="#">Support</a>
        </div>
      </footer>
    </div>
  `,
  styles: [`
    .landing {
      background: #0A0D1A;
      min-height: 100vh;
    }

    .nav {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 20px 5vw;
      border-bottom: 1px solid rgba(255,255,255,0.06);
      position: sticky;
      top: 0;
      z-index: 100;
      backdrop-filter: blur(20px);
      background: rgba(10, 13, 26, 0.85);
    }

    .nav-brand {
      font-family: 'Space Grotesk', sans-serif;
      font-size: 22px;
      font-weight: 800;
    }

    .nav-links {
      display: flex;
      align-items: center;
      gap: 24px;
    }

    .nav-links a {
      color: #A0A3C4;
      font-size: 14px;
      font-weight: 500;
      text-decoration: none;
      transition: color 0.2s;
    }

    .nav-links a:hover { color: #F0F0FF; }

    /* Hero */
    .hero {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 100px 5vw 80px;
      min-height: 90vh;
      position: relative;
      overflow: hidden;
      gap: 60px;
    }

    .hero-glow {
      position: absolute;
      width: 600px;
      height: 600px;
      border-radius: 50%;
      background: radial-gradient(circle, rgba(108,99,255,0.15) 0%, transparent 70%);
      top: 50%;
      left: 30%;
      transform: translate(-50%, -50%);
      pointer-events: none;
    }

    .hero-content {
      max-width: 600px;
      z-index: 2;
    }

    .hero-badge {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      background: rgba(108, 99, 255, 0.15);
      border: 1px solid rgba(108, 99, 255, 0.3);
      padding: 8px 16px;
      border-radius: 20px;
      font-size: 13px;
      font-weight: 600;
      color: #8B85FF;
      margin-bottom: 24px;
    }

    .hero-title {
      font-size: clamp(42px, 5vw, 72px);
      line-height: 1.1;
      margin-bottom: 24px;
      font-weight: 800;
    }

    .hero-description {
      font-size: 18px;
      color: #A0A3C4;
      line-height: 1.7;
      margin-bottom: 40px;
    }

    .hero-actions {
      display: flex;
      gap: 16px;
      flex-wrap: wrap;
      margin-bottom: 48px;
    }

    .hero-stats {
      display: flex;
      align-items: center;
      gap: 32px;
    }

    .stat-item {
      display: flex;
      flex-direction: column;
    }

    .stat-number {
      font-size: 32px;
      font-weight: 800;
      font-family: 'Space Grotesk', sans-serif;
      color: #F0F0FF;
    }

    .stat-label {
      font-size: 13px;
      color: #A0A3C4;
    }

    .stat-divider {
      width: 1px;
      height: 40px;
      background: rgba(255,255,255,0.1);
    }

    /* Floating Cards */
    .hero-visual {
      position: relative;
      width: 380px;
      height: 400px;
      flex-shrink: 0;
    }

    .floating-card {
      background: rgba(255,255,255,0.06);
      border: 1px solid rgba(255,255,255,0.1);
      border-radius: 16px;
      padding: 20px;
      backdrop-filter: blur(20px);
      position: absolute;
      animation: float 6s ease-in-out infinite;
    }

    .floating-card h4 { font-size: 16px; margin: 8px 0 4px; }
    .floating-card p { font-size: 13px; color: #A0A3C4; }

    .card-header { margin-bottom: 8px; }
    .match-badge {
      background: rgba(0,212,170,0.15);
      color: #00D4AA;
      padding: 4px 12px;
      border-radius: 20px;
      font-size: 12px;
      font-weight: 700;
    }

    .status-chip {
      display: inline-block;
      padding: 3px 10px;
      border-radius: 20px;
      font-size: 12px;
      font-weight: 600;
      margin-top: 10px;
    }

    .status-chip.applied { background: rgba(96,179,255,0.15); color: #60B3FF; }
    .status-chip.pending { background: rgba(255,184,0,0.15); color: #FFB800; }

    .card-1 { top: 0; left: 0; width: 240px; animation-delay: 0s; }
    .card-2 { top: 140px; right: 0; width: 240px; animation-delay: 2s; }
    .card-3 {
      bottom: 30px;
      left: 40px;
      width: 220px;
      animation-delay: 4s;
      background: rgba(108,99,255,0.12);
      border-color: rgba(108,99,255,0.3);
    }

    .notification {
      font-size: 15px;
      font-weight: 600;
      color: #8B85FF;
    }

    @keyframes float {
      0%, 100% { transform: translateY(0px); }
      50% { transform: translateY(-15px); }
    }

    /* Features */
    .features {
      padding: 100px 5vw;
      text-align: center;
    }

    .section-title {
      font-size: clamp(28px, 4vw, 48px);
      margin-bottom: 16px;
    }

    .section-subtitle {
      color: #A0A3C4;
      font-size: 18px;
      margin-bottom: 64px;
    }

    .features-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
      gap: 24px;
    }

    .feature-card {
      padding: 32px;
      text-align: left;
    }

    .feature-icon { font-size: 40px; margin-bottom: 16px; }
    .feature-card h3 { font-size: 20px; margin-bottom: 12px; }
    .feature-card p { color: #A0A3C4; line-height: 1.6; }

    /* How It Works */
    .how-it-works {
      padding: 100px 5vw;
      text-align: center;
    }

    .steps-grid {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 24px;
      margin-top: 64px;
      flex-wrap: wrap;
    }

    .step-card {
      background: rgba(255,255,255,0.04);
      border: 1px solid rgba(255,255,255,0.08);
      border-radius: 20px;
      padding: 40px 32px;
      text-align: left;
      max-width: 260px;
    }

    .step-number {
      font-size: 48px;
      font-weight: 800;
      font-family: 'Space Grotesk', sans-serif;
      background: linear-gradient(135deg, #6C63FF, #00D4AA);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      margin-bottom: 16px;
    }

    .step-card h3 { font-size: 20px; margin-bottom: 12px; }
    .step-card p { color: #A0A3C4; line-height: 1.6; font-size: 14px; }

    .step-arrow {
      font-size: 32px;
      color: #5A5D7A;
    }

    /* CTA */
    .cta-section {
      padding: 80px 5vw;
      text-align: center;
    }

    .cta-card {
      max-width: 700px;
      margin: 0 auto;
      padding: 60px 40px;
    }

    .cta-card h2 { font-size: 36px; margin-bottom: 16px; }
    .cta-card p { color: #A0A3C4; font-size: 18px; margin-bottom: 32px; }

    /* Footer */
    .footer {
      border-top: 1px solid rgba(255,255,255,0.06);
      padding: 40px 5vw;
      text-align: center;
      display: flex;
      align-items: center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: 16px;
    }

    .footer-brand { font-size: 18px; font-weight: 700; }
    .footer p { color: #5A5D7A; font-size: 14px; }
    .footer-links { display: flex; gap: 24px; }
    .footer-links a { color: #5A5D7A; font-size: 14px; }
    .footer-links a:hover { color: #A0A3C4; }

    @media (max-width: 900px) {
      .hero { flex-direction: column; padding: 60px 5vw; min-height: auto; }
      .hero-visual { display: none; }
      .step-arrow { display: none; }
      .footer { flex-direction: column; text-align: center; }
    }
  `]
})
export class LandingPageComponent implements OnInit {
  constructor(private authService: AuthService, private router: Router) { }

  ngOnInit() {
    if (this.authService.isLoggedIn()) {
      this.router.navigate(['/dashboard']);
    }
  }
}
