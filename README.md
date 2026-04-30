# Spring Job Portal

A microservices-based hiring platform with JWT authentication, role-based access control, job posting, applications, resume upload/parsing, and recruiter-facing candidate matching.

---

## What This Project Includes

- User registration/login with JWT
- Role-based access (`USER`, `RECRUITER`, `ADMIN`)
- Job CRUD and listing
- Application workflow
- Resume upload + parsing (PDF/DOCX)
- Candidate matching (heuristic/keyword scoring)
- API Gateway + service discovery
- Docker Compose environment for end-to-end local run

---

## Architecture Overview

```text
Browser (localhost:3000)
    |
    |  same-origin calls: /auth/*, /api/*
    v
Frontend Nginx (jobportal-frontend)
    |
    v
API Gateway (localhost:8080)
    |-- /auth/**         -> auth-service
    |-- /api/users/**    -> user-service
    |-- /api/jobs/**     -> job-service
    |-- /api/applications/** -> application-service
    |-- /api/resumes/**  -> resume-service
    |
    +--> auth-service /auth/introspect for token validation

Service Discovery: Eureka (localhost:8761)
Data: PostgreSQL (external) + Redis (container)
```

---

## Services and Responsibilities

| Service | Default Port | Responsibility |
|---|---:|---|
| `frontend` | `3000` | Static HTML/JS UI served by Nginx |
| `gateway` | `8080` | Single API entrypoint, routing, auth introspection |
| `eureka-server` | `8761` | Service discovery |
| `auth-service` | `8081` | Register/login, JWT issue/validate, introspection |
| `user-service` | `8082` | User profile APIs |
| `job-service` | `8083` | Job posting and listing (Redis-backed cache) |
| `application-service` | `8084` | Job applications |
| `resume-service` | `8085` | Resume upload, parsing, candidate ranking |
| `redis` | `6379` | Cache used by job-service |

---

## Tech Stack

- Java 21, Spring Boot 3.x
- Spring Security, Spring Data JPA
- Spring Cloud Gateway + Netflix Eureka
- PostgreSQL, Redis
- Apache Tika (resume text extraction)
- Frontend: Vanilla JS modules + TailwindCSS (CDN)
- Docker + Docker Compose

---

## Prerequisites

1. Docker Desktop (or Docker Engine + Compose plugin)
2. PostgreSQL running on host machine
3. A DB created (default: `jobportal_micro`)
4. Correct DB credentials in `.env`

> On Docker Desktop (Windows/macOS), containers use `host.docker.internal` to reach host PostgreSQL.

---

## Quick Start (Recommended: Docker Compose)

### 1) Clone and configure environment

```bash
git clone <your-repo-url>
cd Spring-JobPortal
```

Create `.env` from template:

- Windows:
  ```powershell
  copy env.example .env
  ```
- macOS/Linux:
  ```bash
  cp env.example .env
  ```

### 2) Update required `.env` values

At minimum:

- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `JWT_SECRET` (Base64-encoded secret, >= 32 decoded bytes)

Optional:

- `ADMIN_EMAILS`
- mail settings (`SPRING_MAIL_*`)
- `OPENAI_API_KEY` (if used by your current resume/matching extensions)

### 3) Build and run

```bash
docker compose up -d --build
```

### 4) Open the app

- Frontend: [http://localhost:3000](http://localhost:3000)
- Gateway: [http://localhost:8080](http://localhost:8080)
- Eureka dashboard: [http://localhost:8761](http://localhost:8761)

### 5) Check health quickly

```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8081/actuator/health
```

---

## API Entry Points (via Gateway)

Base URL: `http://localhost:8080`

Common endpoints:

- `POST /auth/register`
- `POST /auth/login`
- `GET /api/jobs/all`
- `POST /api/jobs/post`
- `POST /api/resumes/upload`
- `GET /api/resumes/jobs/{jobId}/candidates`

---

## Roles and Access

| Role | Typical capabilities |
|---|---|
| `USER` | Browse jobs, apply, upload resume |
| `RECRUITER` | Post jobs, run candidate matching |
| `ADMIN` | Full access + admin operations |

`ADMIN_EMAILS` in `.env` can promote existing users to admin at auth-service startup.

---

## Frontend API Behavior

- `Frontend/js/config.js` uses `API_BASE = ''`
- Browser calls same-origin paths (`/auth/*`, `/api/*`)
- `Frontend/nginx.conf` proxies those paths to the gateway

This avoids CORS complexity for local Docker usage.

---

## Local Development (Run Services Without Compose)

You can run each Spring Boot service from IDE/CLI:

```bash
# in each service folder
mvn spring-boot:run
```

Recommended startup order:

1. `eureka-server`
2. `auth-service`
3. `user-service`, `job-service`, `application-service`, `resume-service`
4. `gateway`
5. Frontend (Nginx or static server with API_BASE adjusted)

---

## Operational Commands

### Rebuild and restart all containers

```bash
docker compose down --remove-orphans
docker compose build --no-cache
docker compose up -d --force-recreate
```

### Logs

```bash
docker compose logs -f
docker logs auth-service --tail 200
docker logs api-gateway --tail 200
```

### Running containers

```bash
docker ps
```

---

## Troubleshooting Guide

### 1) Login/API returns 502 Bad Gateway

Check:

1. `api-gateway` container is up
2. `auth-service` is up and healthy
3. Gateway route config is correct (`/auth/**` mapped to auth-service)
4. Frontend Nginx proxy points `/auth/` to gateway

Useful:

```bash
curl -i http://localhost:8080/actuator/health
curl -i http://localhost:8081/actuator/health
```

### 2) Auth service fails at startup

Most common cause: invalid or missing `JWT_SECRET`.

Requirements:

- must be present in `.env`
- must be Base64
- decoded key length must be >= 32 bytes

### 3) 401/403 on protected APIs

- Ensure `Authorization: Bearer <jwt>` is sent
- Ensure token is not expired
- Ensure role has permission

### 4) DB connection errors

- Verify host/port in `SPRING_DATASOURCE_URL`
- Ensure PostgreSQL allows host connections
- Confirm credentials are correct

### 5) No matching candidates

- Upload resumes first
- Verify `resume-service` can reach `job-service` (`JOB_SERVICE_URL`)

---

## Project Structure

```text
Spring-JobPortal/
├── Frontend/                    # Static UI + nginx reverse proxy
├── gateway/                     # API Gateway
├── eureka-server/               # Service registry
├── microservices/
│   ├── auth-service/
│   ├── user-service/
│   ├── job-service/
│   ├── application-service/
│   └── resume-service/
├── docker-compose.yml
├── env.example
├── k8s/                         # Optional Kubernetes manifests
└── README.md
```

---

## Security Notes

- Do not commit `.env` with real secrets
- Rotate credentials if they were ever committed or shared
- Use strong JWT secrets and DB passwords in non-local environments
- Prefer secret managers for production deployments

---

## Contributing

PRs are welcome. Suggested flow:

1. Create feature branch
2. Keep changes scoped and testable
3. Add/update docs if behavior changes
4. Open PR with clear summary and test steps

---

## License

MIT (see `LICENSE`).
