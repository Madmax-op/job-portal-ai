# Spring Job Portal

A full-stack job portal with JWT authentication, role-based access, job listings, applications, resume upload and parsing, and recruiter-facing candidate matching. The system is built as **microservices** behind an **API Gateway** with Eureka service discovery.

## Architecture

| Component | Role |
|-----------|------|
| **Frontend** | Static HTML/JS/CSS (Tailwind), served by Nginx in Docker |
| **api-gateway** | Spring Cloud Gateway, routes to services, JWT introspection via auth-service |
| **eureka-server** | Service discovery |
| **auth-service** | Login, register, JWT, `/auth/introspect`, admin email bootstrap |
| **user-service** | User profiles |
| **job-service** | Job posts (Redis-backed caching) |
| **application-service** | Job applications |
| **resume-service** | Resume storage, parsing (Apache Tika), heuristic candidate–job matching |

PostgreSQL is expected **outside** the compose file by default (`host.docker.internal`). Redis is included for job-service.

## Tech stack

- **Java 21**, Spring Boot 3.2+, Spring Security, Spring Data JPA  
- **PostgreSQL**, Redis (job listings cache)  
- **Eureka**, Spring Cloud Gateway  
- **Frontend**: vanilla ES modules, Tailwind (CDN)  
- **Documents**: Apache Tika for PDF/DOCX text extraction  

Candidate matching uses **server-side keyword/heuristic scoring** (not a hosted ML model). You can replace it with Spring AI or an embedding API later.

## Prerequisites

- **Docker** and **Docker Compose** (for the recommended run)  
- **PostgreSQL** with a database (e.g. `jobportal_micro`) and credentials matching your config  
- On **Windows/macOS** Docker Desktop: `host.docker.internal` must reach your Postgres host  

## Quick start (Docker Compose)

1. **Clone and configure**

   ```bash
   git clone <your-repo-url>
   cd Spring-JobPortal
   ```

   Copy `env.example` to `.env` (`cp env.example .env` on macOS/Linux, or `copy env.example .env` on Windows).

   Edit `.env`: set `SPRING_DATASOURCE_*` to your PostgreSQL URL (see comments in `env.example`). Optionally set `ADMIN_EMAILS` (comma-separated emails of users that should become `ADMIN` on auth-service startup; those users must **register first**).

2. **Start the stack**

   ```bash
   docker compose up -d --build
   ```

3. **Open the app**

   | URL | Purpose |
   |-----|---------|
   | http://localhost:3000 | Frontend (via gateway-backed API from Nginx) |
   | http://localhost:8080 | API Gateway only (if you call APIs directly) |
   | http://localhost:8761 | Eureka dashboard |
   | http://localhost:8081 | auth-service (direct; normally use gateway) |

4. **Frontend API base URL**

   With the provided Docker setup, the browser talks to the same origin and Nginx proxies `/api` and `/auth` to the gateway (`Frontend/js/config.js` uses `API_BASE = ''`). For static files opened **without** Nginx, set `API_BASE` to `http://localhost:8080`.

## Service ports (default)

| Service | Port |
|---------|------|
| Gateway | 8080 |
| auth-service | 8081 |
| user-service | 8082 |
| job-service | 8083 |
| application-service | 8084 |
| resume-service | 8085 |
| Eureka | 8761 |
| Frontend (container) | 3000 → 80 |
| Redis | 6379 |

## Roles

| Role | Typical access |
|------|----------------|
| **USER** | Browse jobs, apply, upload resume |
| **RECRUITER** | Manage jobs (where permitted), candidate matching |
| **ADMIN** | Full access; emails in `ADMIN_EMAILS` promoted on auth-service startup |

## Kubernetes

Example manifests live under `k8s/`. Adjust images, secrets, and ingress for your cluster.

## Configuration reference

- **Root**: `env.example` — copy to `.env` for local tooling; Docker Compose can load variables from `.env` when present.  
- **Secrets**: never commit `.env` or real passwords. `JWT_SECRET` and DB credentials must be strong in production.  
- **Candidate matching**: resume-service calls job-service using `JOB_SERVICE_URL` (see `env.example` and `docker-compose.yml`).

## API overview (via gateway, prefix with `http://localhost:8080`)

- `POST /auth/login`, `POST /auth/register` — authentication  
- `GET /api/jobs/all` — public job list  
- `POST /api/jobs/post` — create job (recruiter/admin)  
- `POST /api/resumes/upload` — upload resume (authenticated user)  
- `GET /api/resumes/jobs/{jobId}/candidates` — ranked candidates for a job (recruiter/admin)  

Exact paths may vary slightly; see each service’s controllers for details.

## Troubleshooting

- **401/403 on APIs**: Ensure `Authorization: Bearer <token>` is sent; gateway validates JWT via auth-service.  
- **Database connection errors**: Confirm Postgres is reachable from containers (`host.docker.internal` and port in JDBC URL).  
- **No candidates in matching**: Upload resumes first; ensure job-service is reachable from resume-service (`JOB_SERVICE_URL`).  

## Project layout

```
Spring-JobPortal/
├── Frontend/               # Static UI + Nginx Dockerfile
├── eureka-server/
├── gateway/                # API Gateway
├── microservices/
│   ├── auth-service/
│   ├── user-service/
│   ├── job-service/
│   ├── application-service/
│   └── resume-service/
├── jenkins/                # Jenkinsfile (optional CI)
├── k8s/                    # Optional Kubernetes manifests
├── docker-compose.yml
├── env.example
└── README.md
```

## Contributing

Issues and pull requests are welcome. Keep secrets out of the repository; use `env.example` for placeholders only.

## License

MIT — see [LICENSE](LICENSE).
