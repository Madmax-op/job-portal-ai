# Microservices

This folder contains the new microservices version of the Job Portal backend.

Services (Step 1):
- `auth-service`: JWT login + RBAC (USER/RECRUITER/ADMIN)
- `user-service`: user profiles (no auth logic)
- `job-service`: job CRUD + listings (no auth logic)
- `application-service`: apply to jobs + track job applications
- `resume-service`: upload + parse resumes, expose parsed data

