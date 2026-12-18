# NXTGEN.PORTAL

NXTGEN.PORTAL is a Java/Spring Boot and MySQL application with a responsive HTML/CSS/JavaScript frontend for colleges, students and companies. It includes separate account flows, role-based dashboards, skill profiles and matching, opportunity posts, applications, status updates, notifications, and automatically seeded fictional demonstration records.

## Requirements

- JDK 17 or newer
- Maven 3.8+
- MySQL 8+
- A modern browser; VS Code is recommended

## Run locally

1. Start MySQL. The backend creates `student_db` when the configured MySQL account has database-creation permission. Otherwise, create it manually:

   ```sql
   CREATE DATABASE student_db;
   ```

2. Configure MySQL credentials and a private JWT signing key of at least 32 characters in the backend process environment:

   ```powershell
   $env:SPRING_DATASOURCE_URL = "jdbc:mysql://localhost:3306/student_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
   $env:SPRING_DATASOURCE_USERNAME = "root"
   $env:SPRING_DATASOURCE_PASSWORD = "your-mysql-password"
   $env:JWT_SECRET = "your-private-random-secret-of-at-least-32-characters"
   ```

   The JWT fallback is for local development only. Set a private key and use HTTPS in deployed environments. Do not commit credentials.

   On first startup, if the `users` table is empty, the backend generates and saves fictional sample records in MySQL: 50 students, 10 companies, 5 colleges, 30 placement vacancies, 20 internships, 50 applications, academic and attendance history, skills, projects, certifications, and mentoring records. The seed runs in a database transaction and skips creating duplicate records if users already exist. If the database already has users, startup ensures the three advertised demo login accounts and their basic role profiles exist, refreshing passwords only for accounts marked as demo data; normal registered accounts are not changed.

   Demo account examples (choose the matching role on the login page):

   - Student: `student001@demo.nxtgen.invalid`
   - Company: `company01@demo.nxtgen.invalid`
   - College: `college01@demo.nxtgen.invalid`
   - Shared demo password: `Demo@Portal2026`

   Set `DEMO_SEED_PASSWORD` before the very first startup to use a different password for seeded accounts. Passwords are stored as BCrypt hashes. Demo accounts are for local demonstration only; do not use the default password in a deployed environment.

   The role dashboards also include an Azure OpenAI assistant. Configure its endpoint, API key and deployment in the backend process environment; the API key is never sent to or stored in the frontend:

   ```powershell
   $env:AZURE_OPENAI_ENDPOINT = "https://your-resource.openai.azure.com"
   $env:AZURE_OPENAI_API_KEY = "set-this-locally"
   $env:AZURE_OPENAI_DEPLOYMENT = "your-chat-completions-deployment"
   $env:AZURE_OPENAI_API_VERSION = "2024-10-21"
   ```

   The assistant is unavailable until these values are configured. It receives only the current chat message and role-specific instructions; it does not read portal profiles, student records, or company data. Do not include passwords, credentials, or unnecessary personal data in prompts.

3. Start the API (from the repository root):

   ```powershell
   cd backend
   mvn spring-boot:run
   ```

   Spring Data JPA creates/updates the application tables in the configured database, and the schema bootstrap ensures the notifications table exists. The API listens on `http://localhost:8080`.

4. Open another PowerShell terminal from the repository root and serve the frontend:

   ```powershell
   py -m http.server 5500 --directory frontend
   ```

   Open `http://localhost:5500` in a browser. Alternatively, open the `frontend` folder in VS Code and use Live Server. The API base URL defaults to `http://localhost:8080/api`; to override it, run this in the browser developer console before using the app:

   ```js
   localStorage.setItem('portalApiBase', 'http://localhost:8080/api');
   ```

5. Sign in with a seeded demo account or register a College, Student or Company account from the home page. Accounts are persisted in MySQL; passwords are BCrypt-hashed and API requests use signed bearer tokens.

## Main API routes

- `POST /api/auth/{college|student|company}/register`, `POST /api/auth/login`
- `GET|PUT /api/profile`, `GET /api/dashboard`
- `GET|POST /api/departments`, `GET /api/students`
- `GET|POST /api/skills/student`, `GET|POST /api/skills/required`, `GET /api/skills/match`
- `GET|POST /api/internships`, `GET|POST /api/placements`
- `GET|POST /api/applications`, `PATCH /api/applications/{id}`
- `GET /api/notifications`, `GET /api/colleges`
- `GET /api/company/opportunities` (company-owned posts), `POST /api/assistant/chat`

Role restrictions are enforced by the API in addition to the dashboard navigation. Student skill match is the number of unique required skills found in the student's skill profile divided by the total unique required skills.

## VS Code

Open the repository folder in VS Code. Install the Extension Pack for Java, configure the JDK and MySQL credentials in the integrated terminal, then run the backend and frontend commands above in separate terminals. The backend entry point is `backend/src/main/java/com/portal/Main.java`. The Maven project is under `backend/`; static pages and assets are under `frontend/`.
