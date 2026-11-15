# Virtual Incubator System (VIS)

A production-ready **Virtual Incubator System (VIS)** backend built from scratch using **Spring Boot 3.3.x (Java 17/21)**, adhering to a **Modular Monolith (Package-by-Feature)** architecture with a strict **4-Layer Internal Architecture** (`Controller -> Service -> Repository -> Entity`).

---

## 🏛️ Architecture & Package Structure

The codebase is organized under `com.vis.incubator`:

```
com.vis.incubator/
├── common/
│   ├── config/          # SecurityConfig (RoleHierarchy), JwtConfig, MailConfig, CorsConfig, DataSeeder
│   ├── security/        # JwtService (JJWT 0.12.6), JwtAuthenticationFilter, CustomUserDetailsService
│   ├── exception/       # GlobalExceptionHandler (@RestControllerAdvice), Custom Domain Exceptions
│   └── response/        # Standardized ApiResponse<T> wrapper
└── modules/
    ├── auth/            # AuthController, DTOs, EmailVerificationToken, TokenRepository, AuthService, EmailService
    ├── user/            # UserManagementController, DTOs, User, UserRepository, UserManagementService, Role, AccountStatus
    └── cms/             # CmsFormController, DTOs, RoleFormFieldConfig, UserSubmittedField, Repositories, CmsFormService
```

- **Record DTOs**: Controllers and services exclusively expose and accept Java `record` DTOs. JPA entities are never exposed in API contracts.
- **Database Agnosticism**: 100% standard JPA/Hibernate 6 annotations. No vendor-specific native queries or custom SQL types (`columnDefinition = "JSON"`). Runs seamlessly on MySQL, MariaDB, PostgreSQL, or H2.

---

## 👥 Roles & Onboarding State Machine

### Roles
| Role | Public Signup? | Approval Workflow |
|---|---|---|
| **ADMIN** | No (Seeded) | Full system administration and CMS schema management. Inherits all `MANAGER` privileges via `RoleHierarchy`. |
| **MANAGER** | No (Seeded) | Can list pending users, approve/reject accounts, deactivate/reactivate users. |
| **VENTURE** | Yes | Email Verification Required ➡️ `PENDING_MANAGER_APPROVAL` ➡️ Manager Approval Required ➡️ `ACTIVE` |
| **MENTOR** | Yes | Email Verification Required ➡️ `PENDING_MANAGER_APPROVAL` ➡️ Manager Approval Required ➡️ `ACTIVE` |
| **INVESTOR** | Yes | Email Verification Required ➡️ `PENDING_MANAGER_APPROVAL` ➡️ Manager Approval Required ➡️ `ACTIVE` |
| **LEARNER** | Yes | Email Verification Only ➡️ Automatically becomes `ACTIVE` (no manager approval required) |

### Account Status State Machine
- `PENDING_EMAIL_VERIFICATION`: Initial state on registration.
- `PENDING_MANAGER_APPROVAL`: Set after email verification for `VENTURE`, `MENTOR`, and `INVESTOR`.
- `ACTIVE`: Set immediately after email verification for `LEARNER`, or upon Manager approval for `VENTURE`, `MENTOR`, and `INVESTOR`.
- `REJECTED`: Set if a Manager rejects registration.
- `DEACTIVATED`: Set if a Manager or Admin deactivates an account.

> **Strict Login Rule:** Users can **ONLY** authenticate and receive a JWT if their status is `ACTIVE`. Any other status returns `403 Forbidden` with the user's current status and an explanatory message.

---

## 📋 CMS-Driven Dynamic Signup Fields

Each role has dynamic signup form requirements stored in the database and managed via CMS:
- **Public Schema Endpoint**: `GET /api/v1/cms/forms/{role}`
- **Admin Configuration**: `POST`, `PUT`, `PATCH`, `DELETE` at `/api/v1/cms/forms/**`
- **Dynamic Field Types**: `TEXT`, `NUMBER`, `URL`, `SELECT`, `FILE_URL`
- **Strict Validation**: During `POST /api/v1/auth/register`, all submitted dynamic fields are dynamically validated against the role's active configuration in the DB (required fields, regex patterns, allowed select options, URL formats).

---

## 🚀 Getting Started

### 1. Prerequisites
- **Java 17** or **Java 21**
- **XAMPP MySQL/MariaDB** running on `localhost:3306` (or any MySQL instance)

### 2. Database Setup
Ensure MySQL is started in XAMPP. The database `vis_db` will be auto-created if it does not already exist:
```
jdbc:mysql://localhost:3306/vis_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC
Username: root
Password: (empty)
```

### 3. Running the Application
Using the included Maven wrapper script:
```powershell
.\mvn.cmd spring-boot:run
```

### 4. Default Seeded Accounts
On application startup, the `DataSeeder` automatically initializes:
- **Admin**: `admin@vis.com` / `Admin@123` (`Role.ADMIN`, `ACTIVE`)
- **Manager**: `manager@vis.com` / `Manager@123` (`Role.MANAGER`, `ACTIVE`)
- **Default CMS Form Fields** for `LEARNER`, `VENTURE`, `MENTOR`, and `INVESTOR`.

---

## 🧪 Automated Integration Testing

The test suite runs against an in-memory **H2 database** (`application-test.yml`):
```powershell
.\mvn.cmd test
```

### Included Tests:
1. `CmsFormFlowIntegrationTest`: Verifies Admin JWT authentication, dynamic schema field creation via CMS, and public schema retrieval.
2. `LearnerOnboardingIntegrationTest`: Verifies `LEARNER` registration, login block before email verification, verification transition directly to `ACTIVE`, and successful JWT login.
3. `VentureMentorInvestorOnboardingTest`: Verifies dynamic field validation rejection (missing fields/invalid regex), email verification transition to `PENDING_MANAGER_APPROVAL`, login block, Manager approval to `ACTIVE`, successful login, and Manager deactivation with subsequent login block.

---

## 📮 Postman Collection

Import `postman/vis-postman-collection.json` into Postman.

The collection includes 4 organized folders with pre-configured request bodies and test scripts (`pm.test`) that automatically extract variables (`{{adminToken}}`, `{{managerToken}}`, `{{userToken}}`, `{{verificationToken}}`, `{{pendingUserId}}`):
1. **01 - Admin & CMS Setup**
2. **02 - Learner Direct Onboarding Flow**
3. **03 - Venture / Mentor / Investor Approval Flow**
4. **04 - Manager Approval & Deactivation Flow**

## ☁️ Render Deployment

The repository includes `render.yaml`, which defines the Spring Boot web service and
its PostgreSQL database. In Render, choose **New → Blueprint**, connect the GitHub
repository, and apply the blueprint. Add `MAIL_USERNAME` and `MAIL_PASSWORD` in the
service environment variables if email verification is required.

Render provides the API URL after the first successful deployment. The service uses
the `PORT` value supplied by Render and connects to the provisioned PostgreSQL
database automatically.

## 🚂 Railway Deployment

Railway can deploy this repository using the included `Dockerfile` and
`railway.toml`. Create a Railway project, add a **MySQL** service, then deploy
this GitHub repository as a service. Railway's MySQL variables
(`MYSQLHOST`, `MYSQLPORT`, `MYSQLDATABASE`, `MYSQLUSER`, and `MYSQLPASSWORD`)
are read automatically by the application. Set `JWT_SECRET` in the service
variables before using the API.
