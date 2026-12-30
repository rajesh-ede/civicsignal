# CIVICSIGNAL
### Smart Civic Issue Intelligence & Resolution Platform

**From Citizen Reports to Real-World Resolution.**

CIVICSIGNAL is a full-stack civic issue management platform designed to connect citizens with municipal departments and streamline the reporting, assignment, tracking, and resolution of public infrastructure issues.

The platform enables citizens to report civic problems, department officers to manage and assign issues, and field workers to complete assigned tasks with resolution evidence.

---

## Key Features

### Citizen
- Secure registration and login.
- Report civic issues with descriptions, photos, and location details.
- View submitted reports and track issue progress.
- Receive notifications about issue updates.

### Department Officer
- Manage civic issues within authorized departments.
- Review reports and duplicate suggestions.
- Assign field workers to issues.
- Review submitted resolution evidence and approve or reject resolutions.
- View department-level analytics.

### Field Worker
- View assigned civic tasks.
- Accept assignments and update work status.
- Submit resolution details and supporting evidence.
- View completed work history.

### Intelligence and Management
- Duplicate issue detection and suggestions.
- Priority assessment for civic issues.
- Interactive issue location mapping.
- Issue lifecycle and history tracking.
- Role-based access control.

---

## Technology Stack

| Layer | Technologies |
|---|---|
| Backend | Java 17, Spring Boot 3.5 |
| Security | Spring Security, JWT, BCrypt |
| Database | PostgreSQL 17 |
| Persistence | Spring Data JPA, Hibernate |
| Frontend | React, JavaScript, Vite |
| Styling | Tailwind CSS |
| HTTP Client | Axios |
| Mapping | Leaflet, React Leaflet |
| Build Tool | Maven |
| Version Control | Git, GitHub |

---

## System Workflow

1. A citizen registers and logs in.
2. The citizen submits a civic issue report with relevant details and location.
3. The platform evaluates possible duplicate reports and provides suggestions for review.
4. A department officer reviews the issue and assigns an eligible field worker.
5. The field worker accepts the assignment and starts working.
6. The field worker submits resolution details and supporting evidence.
7. The department officer reviews the submitted resolution.
8. Once approved, the issue is marked as resolved.

**Important:** Duplicate suggestions are reviewed by authorized users. Reports are not automatically merged.

---

## User Roles

- `CITIZEN`
- `ADMIN`
- `DEPARTMENT_OFFICER`
- `FIELD_WORKER`

The application enforces role-based authorization and department-level access restrictions.

---

## Project Structure

```text
CIVICSIGNAL/
├── civicsignal-backend/
│   ├── src/
│   ├── pom.xml
│   └── .env.example
│
├── civicsignal-frontend/
│   ├── src/
│   ├── public/
│   └── package.json
│
├── database/
│   └── Database scripts
│
├── .gitignore
└── README.md
```

---

## Prerequisites

Install the following before running the application:

- Java 17
- Node.js and npm
- PostgreSQL 17
- Git

---

## Running Locally

### 1. Clone the repository

```bash
git clone https://github.com/rajesh-ede/civicsignal.git
cd civicsignal
```

### 2. Configure PostgreSQL

Create a PostgreSQL database named:

```sql
CREATE DATABASE civicsignal_db;
```

Configure your local database credentials and environment variables using the backend `.env.example` as a reference.

Never commit real credentials or JWT secrets.

### 3. Start the backend

```bash
cd civicsignal-backend
```

Set the required environment variables in your terminal or IDE run configuration:

```text
DB_URL=jdbc:postgresql://localhost:5432/civicsignal_db
DB_USERNAME=postgres
DB_PASSWORD=your_postgresql_password
JWT_SECRET=your_random_secret_of_at_least_32_characters
```

Then execute:

```bash
.\mvnw.cmd spring-boot:run
```

Backend URL:

```text
http://localhost:8080
```

### 4. Start the frontend

Open another terminal:

```bash
cd civicsignal-frontend
npm install
```

Configure the frontend `.env` file:

```env
VITE_API_BASE_URL=http://localhost:8080/api
```

Start the development server:

```bash
npm run dev
```

Frontend URL:

```text
http://localhost:5173
```

---

## Testing

The backend automated test suite was successfully executed.

- **Tests executed:** 92
- **Failures:** 0
- **Errors:** 0
- **Skipped:** 0

Run backend tests using:

```bash
cd civicsignal-backend
.\mvnw.cmd clean test
```

---

## Security Highlights

- JWT-based authentication.
- BCrypt password hashing.
- Role-based endpoint authorization.
- Department-level access restrictions.
- Account status validation.
- Protected user credentials.
- Environment-based secret configuration.

---

## Project Objective

CIVICSIGNAL demonstrates how Java, Spring Boot, React, and PostgreSQL can be combined to build a practical civic technology platform.

The project focuses on clean backend architecture, object-oriented programming, REST API development, database design, authentication, authorization, business-rule validation, and end-to-end workflow management.

---

## Author

**Team Kummeddammmm**

GitHub: [@rajesh-ede](https://github.com/rajesh-ede)

---

*Built as a full-stack Java portfolio project.*