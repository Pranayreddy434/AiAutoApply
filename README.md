# ⚡ AutoApply AI - Production-Ready Job Application Automation Platform

> AI-powered job application automation platform built with Angular 17, Spring Boot, PostgreSQL, JWT, OpenAI/Gemini, and Playwright.

## 🏗️ System Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                        Angular 17 Frontend                       │
│  Landing Page │ Login/Signup │ Dashboard │ Jobs │ Applications   │
│  Resume Upload │ Profile │ Application Tracker                   │
└──────────────────────────┬──────────────────────────────────────┘
                           │ REST API + JWT
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│                     Spring Boot Backend (Java 17)                │
│  ┌──────────────┐ ┌─────────────┐ ┌──────────────────────────┐ │
│  │ Auth Service │ │ Job Service │ │  Application Service      │ │
│  │ (JWT Auth)   │ │ (Matching)  │ │  (Tracking + Auto-Apply)  │ │
│  └──────────────┘ └─────────────┘ └──────────────────────────┘ │
│  ┌──────────────┐ ┌─────────────┐ ┌──────────────────────────┐ │
│  │ Resume Parser│ │  AI Service │ │  Automation Service       │ │
│  │ (Apache Tika)│ │OpenAI/Gemini│ │  (Playwright Browser Bot) │ │
│  └──────────────┘ └─────────────┘ └──────────────────────────┘ │
└──────────────────────────┬──────────────────────────────────────┘
                           │ JPA / Hibernate
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│                     PostgreSQL Database                          │
│     users │ jobs │ applications                                  │
└─────────────────────────────────────────────────────────────────┘
```

## 📁 Project Structure

```
AutoJobApply/
├── backend/                          # Spring Boot application
│   ├── src/main/java/com/autoapply/
│   │   ├── AutoApplyApplication.java # Main entry point
│   │   ├── controller/               # REST controllers
│   │   │   ├── AuthController.java   # /api/auth/**
│   │   │   ├── UserController.java   # /api/users/**
│   │   │   ├── JobController.java    # /api/jobs/**
│   │   │   └── ApplicationController.java
│   │   ├── service/                  # Business logic
│   │   │   ├── AuthService.java      # Registration, login, JWT
│   │   │   ├── AiService.java        # OpenAI/Gemini integration
│   │   │   ├── ResumeParserService.java  # Tika resume parsing
│   │   │   ├── JobService.java       # Job matching
│   │   │   ├── ApplicationService.java   # Application tracking
│   │   │   └── AutomationService.java    # Playwright automation
│   │   ├── model/                    # JPA entities
│   │   ├── dto/                      # Request/Response DTOs
│   │   ├── repository/               # Spring Data repositories
│   │   ├── security/                 # JWT filter + UserDetails
│   │   ├── config/                   # Security + OpenAPI Spring config
│   │   └── exception/                # Custom exceptions + global handler
│   ├── src/main/resources/
│   │   ├── application.yml           # App configuration
│   │   └── db/migration/             # Flyway scripts
│   └── pom.xml                       # Maven dependencies
├── frontend/                         # Angular 17 SPA
│   ├── src/app/
│   │   ├── pages/                    # Page components
│   │   │   ├── landing-page/         # Marketing landing page
│   │   │   ├── login/                # Login with split layout
│   │   │   ├── signup/               # Registration page
│   │   │   ├── dashboard/            # Stats + pipeline overview
│   │   │   ├── job-list/             # Browse + AI matching
│   │   │   ├── resume-upload/        # Upload + parse resume
│   │   │   ├── application-tracker/  # Track all applications
│   │   │   └── profile/              # User settings
│   │   ├── services/                 # Angular services
│   │   ├── models/                   # TypeScript interfaces
│   │   ├── guards/                   # Auth guard
│   │   └── interceptors/             # JWT interceptor
│   └── src/styles.scss               # Global dark theme CSS
├── docker-compose.yml                # Docker services
├── .env.example                      # Environment template
└── README.md
```

## 🚀 Quick Start

### Prerequisites
- Java 17+
- Node.js 18+
- PostgreSQL 15+ (or Docker)
- Maven 3.9+

### 1. Clone and Setup
```bash
git clone <your-repo>
cd AutoJobApply
cp .env.example .env
# Edit .env with your API keys
```

### 2. Start with Docker (Recommended)
```bash
# Copy env file
cp .env.example .env

# Edit .env with your keys
notepad .env

# Start all services
docker-compose up -d

# Backend available at: http://localhost:8080
# Swagger UI: http://localhost:8080/swagger-ui/index.html
# PgAdmin: http://localhost:5050
```

### 3. Local Development

**Backend:**
```bash
cd backend
# Set environment variables or edit application.yml
mvn spring-boot:run
```

**Frontend:**
```bash
cd frontend
npm install
npm start
# Angular app at: http://localhost:4200
```

## 🔑 Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `DB_HOST` | PostgreSQL host | localhost |
| `DB_NAME` | Database name | autoapply_db |
| `DB_USERNAME` | DB username | postgres |
| `DB_PASSWORD` | DB password | postgres |
| `JWT_SECRET` | JWT signing secret (min 32 chars) | *required* |
| `OPENAI_API_KEY` | OpenAI API key | *required* |
| `GEMINI_API_KEY` | Google Gemini API key | optional |
| `AI_PROVIDER` | `openai` or `gemini` | openai |
| `CORS_ORIGINS` | Allowed CORS origins | http://localhost:4200 |

## 🌐 REST API Reference

### Authentication
| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/auth/register` | Register a new user |
| `POST` | `/api/auth/login` | Login, returns JWT tokens |
| `POST` | `/api/auth/refresh` | Refresh access token |

### Users
| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/users/me` | Get current user profile |
| `PUT` | `/api/users/me` | Update profile |
| `POST` | `/api/users/me/resume` | Upload resume (multipart) |
| `GET` | `/api/users/me/dashboard` | Dashboard statistics |

### Jobs
| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/jobs?page=0&size=20&keyword=Java` | Browse jobs |
| `GET` | `/api/jobs/matching` | AI-matched jobs (>60% score) |
| `GET` | `/api/jobs/{id}` | Job details |

### Applications
| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/applications` | All user applications |
| `POST` | `/api/applications?jobId=1&generateCoverLetter=true` | Create application |
| `POST` | `/api/applications/{id}/auto-apply` | Trigger auto-apply bot |
| `PATCH` | `/api/applications/{id}/status` | Update status |
| `POST` | `/api/applications/{id}/cover-letter?jobId=1` | AI cover letter |
| `DELETE` | `/api/applications/{id}` | Remove application |

## 🗄️ Database Schema

```sql
users          → id, name, email, password, resume_url, skills, experience, ...
jobs           → id, title, company, description, required_skills, job_url, source, ...
applications   → id, user_id, job_id, match_score, status, cover_letter, applied_date, ...
```

## 🤖 AI Integration

The platform uses **OpenAI GPT-4 Turbo** (or **Google Gemini Pro**) for:

1. **Resume Enhancement** — Extract structured data from raw resume text  
2. **Match Scoring** — Calculate 0-100% compatibility between resume and job  
3. **Cover Letter Generation** — Personalized cover letters per job  
4. **Resume Optimization** — Rewrite resume bullet points for each job  

**Switch AI provider** in `.env`: `AI_PROVIDER=gemini`

## 🎭 Auto-Apply Bot (Playwright)

The `AutomationService.java` uses Microsoft Playwright to:
1. Navigate to the job application URL
2. Detect the apply button (multiple selector patterns)
3. Fill form fields (name, email, phone, LinkedIn URL)
4. Upload the resume file
5. Fill cover letter textarea (if present)
6. Submit the application
7. Take a screenshot as proof

> **Note:** Auto-apply works best with simple application forms. Complex portals (Workday, Greenhouse) may require manual application.

## 📦 Deployment

### Backend — Docker on Railway / Render

```bash
# Build Docker image
cd backend
docker build -t autoapply-backend .

# Push to registry and deploy to Railway/Render
# Set environment variables on the platform
```

### Frontend — Vercel

```bash
cd frontend
npm run build:prod
# Deploy dist/autoapply-frontend/browser to Vercel
# Or connect GitHub repo to Vercel for auto-deploy
```

### Database — Supabase PostgreSQL

1. Create a project at [supabase.com](https://supabase.com)
2. Copy the connection string from Settings → Database
3. Set `DB_HOST`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` in your backend env vars
4. Flyway migrations will auto-run on startup

## 🧪 Testing

```bash
# Backend tests
cd backend
mvn test

# Frontend tests
cd frontend
npm test
```

## 📊 Features Summary

| Feature | Technology |
|---------|-----------|
| Authentication | Spring Security + JWT (JJWT 0.12) |
| Resume Parsing | Apache Tika 2.9 |
| AI Matching | OpenAI GPT-4 / Google Gemini |
| Auto-Apply Bot | Microsoft Playwright 1.42 |
| Database ORM | Spring Data JPA + Hibernate |
| Database Migrations | Flyway |
| API Docs | SpringDoc OpenAPI (Swagger UI) |
| Frontend | Angular 17 (Standalone components) |
| UI Design | Custom dark theme with glassmorphism |
| Containerization | Docker + Docker Compose |

## 💡 Tips

- Start with **Gemini** (free tier) for AI during development
- Use the **Swagger UI** at `/swagger-ui/index.html` to test APIs
- Enable **PgAdmin** with `docker-compose --profile dev up -d`
- The auto-apply bot works best on simple company career pages

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes
4. Push and open a Pull Request

---

Made with ❤️ by AutoApply AI Team
