# HireQuark Backend (Spring Boot + PostgreSQL)

Production REST API for **HireQuark**, a full-stack Job Recruitment Portal built with **Java 17**, **Spring Boot**, **Spring Security**, **JPA/Hibernate**, and **PostgreSQL**.

- **Live Web App (HTTPS):** https://hirequark.vercel.app
- **Live API Base URL (HTTPS):** https://hirequark-backend.onrender.com
- **Frontend Repository:** https://github.com/prathmesh789/hirequark-frontend

## Key Features

- **Role-Based Auth & 2FA Email OTP:** Candidate and Recruiter sign-up/login with BCrypt password hashing, `SecureRandom` 6-digit 2FA OTP (5-minute expiry, HTTPS Brevo Email API + SMTP support), and stateless HS256 JWT stored in `HttpOnly` auth cookies.
- **Persistent Multipart Uploads:** Validated PDF resume (max 5MB) and profile photo/company logo (max 2MB) uploads persisted in PostgreSQL (`stored_files` `BYTEA` table) with inline PDF viewing and image streaming.
- **Jobs CRUD & Search:** Public job listing with case-insensitive keyword search (`ILIKE`), plus Recruiter-only create, edit, delete, and My Posted Jobs endpoints.
- **Applications Workflow:** Duplicate-safe job applications (`UNIQUE(candidate_id, job_id)`), Candidate application tracking, and Recruiter applicant review with `APPLIED` / `SHORTLISTED` / `REJECTED` status updates.
- **Global Error Handling:** Consistent JSON error responses (`400`, `401`, `403`, `404`, `409`, `500`) via `@RestControllerAdvice`.

## Environment Variables (Production)

| Variable | Description | Example |
|---|---|---|
| `PORT` | HTTP port injected by cloud host | `8080` |
| `SPRING_DATASOURCE_URL` | PostgreSQL JDBC URL | `jdbc:postgresql://<host>/<db>?sslmode=require` |
| `SPRING_DATASOURCE_USERNAME` | PostgreSQL username | `neondb_owner` |
| `SPRING_DATASOURCE_PASSWORD` | PostgreSQL password | *(secret)* |
| `JWT_SECRET` | HS256 signing key (min 32 bytes) | *(random 64-char secret)* |
| `COOKIE_SECURE` | Enable `Secure` + `SameSite=None` for HTTPS | `true` |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend origin(s), comma-separated | `https://hirequark.vercel.app` |
| `BREVO_API_KEY` | Brevo HTTPS transactional email API key | *(optional, recommended on Render Free Tier)* |
| `BREVO_SENDER_EMAIL` | Verified sender email in Brevo | `you@gmail.com` |
| `OTP_DEMO_MODE` | Show demo OTP if no email provider configured | `false` |

## Run Locally

1. Create `src/main/resources/application-local.properties` (gitignored) with your local PostgreSQL credentials.
2. Run with Maven / IntelliJ:
   ```bash
   mvn spring-boot:run
   ```
3. Health check: `GET http://localhost:8080/api/health`

## Docker Build

```bash
docker build -t hirequark-backend .
docker run -p 8080:8080 hirequark-backend
```
