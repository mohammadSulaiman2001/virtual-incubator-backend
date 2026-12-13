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

## Courses module

`com.vis.incubator.modules.courses` provides course discovery, staff/mentor authoring, targeted assignments,
enrollment, lesson progress, and private S3 playback. Requests and course DTOs use `snake_case` inside the
existing `ApiResponse` envelope. Both `/api/...` and `/api/v1/...` routes are supported.

### API summary

| Method | Endpoint | Access / behavior |
|---|---|---|
| GET | `/api/courses?category=Mentorship&page=0&size=20` | Published PUBLIC courses; learners/ventures also see explicitly assigned courses. Staff see all; mentors additionally see their own drafts/private courses. Filtering occurs before pagination; size is 1–100. |
| GET | `/api/courses/{slug}` | Visible course metadata and ordered lesson outlines. Video URLs require an eligible enrollment or course-management access. Inaccessible courses return 404. |
| POST | `/api/courses/{id}/enroll` | Active LEARNER/VENTURE; validates current visibility. Idempotent, returns 200 with FREE or PENDING_PAYMENT status. |
| PATCH | `/api/courses/lessons/{lessonId}/progress` | Enrolled LEARNER/VENTURE with current access and payment clearance; body `{"completion_percentage":100}`. |
| POST | `/api/courses/{courseId}/assign` | Staff or owning mentor; body `{"target_user_id":123}`. Alias of the permissions endpoint. |
| POST | `/api/admin-or-mentor/courses` | Staff or MENTOR; creates metadata and optional lessons; returns 201. Mentors may create RESTRICTED/PRIVATE only. |
| PUT | `/api/admin-or-mentor/courses/{courseId}` | Staff or owning mentor; replaces metadata, including visibility, publication, and pricing. Omit lessons; ownership remains unchanged. |
| POST | `/api/admin-or-mentor/courses/{courseId}/lessons` | Staff or owning mentor; adds a lesson and recalculates existing enrollment percentages; returns 201. |
| POST | `/api/admin-or-mentor/courses/{courseId}/permissions` | Staff or owning mentor; grants/reassigns access to an active LEARNER/VENTURE; returns 200. |
| DELETE | `/api/admin-or-mentor/courses/{courseId}/permissions/{targetUserId}` | Staff or owning mentor; revokes access. Existing enrollment does not bypass revocation. |
| PUT | `/api/admin-or-mentor/courses/mentors/{mentorId}/ventures/{ventureId}` | ADMIN/MANAGER in the STAFF realm; establishes a mentor–venture relationship. |
| DELETE | `/api/admin-or-mentor/courses/mentors/{mentorId}/ventures/{ventureId}` | STAFF ADMIN/MANAGER; removes the relationship and prevents future mentor grants to this venture. Existing explicit course permissions remain until revoked separately. |

Course creation example:

```json
{
  "title": "Venture Growth",
  "slug": "venture-growth",
  "description": "A guided mentorship curriculum.",
  "instructor_name": "VIS Mentor",
  "thumbnail_url": "https://example.com/course-thumbnail.jpg",
  "category": "Mentorship",
  "published": true,
  "is_paid": false,
  "price": 0.00,
  "currency": "USD",
  "visibility_level": "RESTRICTED",
  "lessons": [
    {
      "title": "Introduction",
      "sequence_order": 1,
      "video_url": "s3://your-private-bucket/courses/venture-growth/intro.mp4",
      "duration_minutes": 15
    }
  ]
}
```

`GET /api/courses/{slug}` returns `data.course`, `data.lessons`, `data.content_unlocked`, and
`data.enrollment` (null before enrollment). Locked lesson outlines have a null `video_url`; raw S3
locations are never returned. Discovery and detail responses use `Cache-Control: no-store`.

### Privacy, payments, and ownership

- An unassigned PRIVATE course is visible only to its creating mentor and STAFF ADMIN/MANAGER.
  Explicit LEARNER/VENTURE assignments also unlock discovery, as required for private course targeting.
  RESTRICTED uses the same explicit-assignment rule. Assignments never expose unpublished courses.
- Mentors can manage only their own courses, assign any active specific learner, and assign ventures
  only when a staff-managed mentor–venture relationship exists. Other mentors receive no implicit
  access to private courses. Staff can override assignments for any course.
- Staff IDs and ecosystem user IDs can overlap. The database therefore uses separate nullable foreign
  keys: `created_by_user_id` / `created_by_staff_user_id` and `assigned_by_user_id` /
  `assigned_by_staff_user_id`, with exactly-one checks. API audit IDs are paired with
  `created_by_realm` or `assigned_by_realm` (`STAFF` / `ECOSYSTEM`). A single polymorphic FK cannot
  enforce referential integrity across both existing identity tables.
- Free courses require a zero price; paid courses require a positive price with at most two decimal
  places. Currency defaults to USD and must be an ISO 4217 code. Paid enrollment returns
  `PENDING_PAYMENT` and blocks videos/progress (progress returns 402). There is no checkout or public
  payment-status mutation endpoint. A future trusted payment integration must verify payment before
  setting PAID. Making a formerly free course paid also locks FREE enrollments until payment.
- Enrollment and permission pairs are unique. Course-row locks serialize enrollment, assignment,
  revocation, course edits, and progress writes. Each lesson stores its own percentage; course progress
  is the integer floor of the average across **all** lessons, including unstarted lessons as zero.
  Repeated updates do not add progress. Completion requires every lesson at 100%; reducing progress or
  adding a lesson can clear completion. A zero-lesson course is never completed.

### Schema and deployment

The repository currently uses Hibernate `ddl-auto=update`; the new entities follow that existing
development workflow. For controlled database deployment, apply
[`001_courses_mysql.sql`](src/main/resources/db/manual/001_courses_mysql.sql) once to an existing VIS
MySQL/MariaDB database, then start with `spring.jpa.hibernate.ddl-auto=validate`. The script adds six
tables and does not alter existing users. It is **manual**, not a Flyway migration, and must run before
Hibernate creates these tables. Back up and review the schema in your normal deployment process.

Set `COURSES_S3_BUCKET` and `AWS_REGION`, and provide AWS credentials through the SDK default credentials
chain (for example a workload IAM role). Store videos as private objects under `courses/`; grant the
application `s3:GetObject` on that prefix. Course videos deliberately bypass the existing public upload
controller and simulated S3 file uploader. The module signs private GET URLs using the
[AWS SDK S3 presigner](https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/examples-s3-presign.html).
Upload/provision actual video objects separately; this module does not upload videos.

`app.courses.video.ttl-seconds` defaults to 300 and is limited to 1–900 seconds. URLs already issued can
remain usable until expiry after access revocation. Without a bucket or usable credentials, an unlocked
detail request fails closed with 503; discovery, locked outlines, enrollment, and progress still work.
No real S3 requests or paid checkout are required by the automated tests.

### Demo data and Postman

Set `COURSES_SEED_DEMO=true` for a tester environment. `CourseDataSeeder` reads UTF-8
`src/main/resources/seed/courses-en.json` and `courses-ar.json`. It creates these four English courses
and four Arabic counterparts whose slugs end in `-ar`, with two lessons per newly seeded course:

| Slug | Visibility | Pricing | Initial audience |
|---|---|---|---|
| `startup-foundations` | PUBLIC | Free | All visitors; learners/ventures can enroll |
| `mentorship-growth` | RESTRICTED | Free | Assigned demo learner and mentored venture |
| `mentor-private-workshop` | PRIVATE | Free | Creator and staff only; no initial assignment |
| `investment-readiness` | PUBLIC | USD 99.00 | Discoverable; enrollment remains pending payment |

Demo ecosystem accounts are `mentor.courses@vis.com`, `learner.courses@vis.com`, and
`venture.courses@vis.com`. Their password is configured by `COURSES_DEMO_PASSWORD` (local default:
`CoursesDemo@123`). Staff passwords are configured by `SEED_ADMIN_PASSWORD` and `SEED_MANAGER_PASSWORD`
(local defaults: `Admin@123` and `Manager@123`). Railway requires explicit staff passwords and an explicit
tester password when creating demo accounts. Existing accounts keep their existing passwords.
Seeded video locations are placeholders; put real objects in the
configured bucket before trying playback.

Public discovery returns four seeded courses (two languages, free and paid). The demo learner and
venture additionally see both restricted mentorship courses. Arabic courses are separate records with
Arabic titles, descriptions, and lessons; this does not add automatic `Accept-Language` translation to
the Courses API. Both catalogs use the same category identifiers so category filters work across them.
Restarting preserves existing course edits, publication choices, and revoked permissions. Previously
seeded English courses are not overwritten or given extra lessons automatically.

Folder **12 – Courses, Permissions, Enrollment & Progress** in
[`vis-postman-collection.json`](postman/vis-postman-collection.json) contains a sequential 23-request
scenario with token/ID capture and positive/negative assertions. It includes both assignment routes,
pricing, revocation, lesson authoring, and mentor relationship management. Set `coursesVideoBucket` to
your configured bucket if applicable. The HTTP companion has matching requests; token/ID capture is
provided by Postman scripts. Every run creates fresh uniquely named demo courses.

Run the focused tests with:

```powershell
.\mvn.cmd "-Dtest=CoursesIntegrationTest,CoursesConcurrencyIntegrationTest,CourseVideoServiceTest" test
```

## GitHub and Railway

The intended Git remote is `https://github.com/mohammadSulaiman2001/virtual-incubator-backend.git`.
This workspace was initialized locally with that URL as `origin`, and GitHub access to the private
repository and its `main` branch was verified. No remote history has been imported
and no commit or push was made during setup. Authenticate GitHub, fetch, and inspect the remote branch
before reconciling local source with any existing history; do not force-push over the hosted project.

The root `Dockerfile` builds the executable JAR with Maven and Java 17 and runs it as a non-root user.
Railway [detects a root Dockerfile automatically](https://docs.railway.com/builds/dockerfiles).
The Windows-only `mvn.cmd` is not used by the deployment build.

For the Railway backend service, use the variables listed in `.env.example`:

1. Set `SPRING_PROFILES_ACTIVE=railway` to load `application-railway.yml`.
2. Reference `MYSQLHOST`, `MYSQLPORT`, `MYSQLDATABASE`, `MYSQLUSER`, and `MYSQLPASSWORD` from the
   existing MySQL service (replace `MySQL` in the reference expressions if your service has another
   name). These are the [Railway MySQL connection variables](https://docs.railway.com/databases/mysql).
   Existing `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `DB_DRIVER` aliases are preserved from the remote
   repository. Standard Spring `SPRING_DATASOURCE_*` environment overrides remain supported.
3. Set a random Base64-encoded secret of at least 32 bytes as `JWT_SECRET`, plus `SEED_ADMIN_PASSWORD`,
   `SEED_MANAGER_PASSWORD`, and `COURSES_DEMO_PASSWORD`. Seeders set passwords only when creating an
   account; changing these variables does not reset existing users.
4. Set `EMAIL_VERIFICATION_BASE_URL` to `https://<backend-domain>/api/auth/verify` and
   `CORS_ALLOWED_ORIGINS` to the frontend origin. Configure SMTP through the `MAIL_*` variables.
5. The Railway profile defaults `COURSES_SEED_DEMO=true` for this tester deployment. Set it to `false`
   when demo accounts/courses should no longer be seeded. This does not delete already seeded data.
6. In Railway's deployment settings, use healthcheck path `/api/common/country-prefixes` and timeout
   `180` seconds. The application uses Railway's `PORT` and handles proxy forwarding headers.
   The existing repository's `railway.toml` is retained with that corrected healthcheck path. For a new
   service, configure these settings in the dashboard; the Dockerfile is detected automatically.

For this existing application, schema updates retain the current Hibernate `update` behavior; set
`HIBERNATE_DDL_AUTO=validate` after managing schema changes separately. Keep one backend replica during
initial seeding. Uploaded local files need a writable persistent volume configured through `UPLOAD_DIR`;
the container filesystem alone is not persistent storage. The existing generic S3 uploader is still a
simulation; course video presigning is separate and requires actual objects and AWS credentials.

Example tester checks after deployment:

```text
GET /api/courses
GET /api/courses/startup-foundations-ar
POST /api/auth/login
{"email":"learner.courses@vis.com","password":"<COURSES_DEMO_PASSWORD>"}
GET /api/courses                  (with the learner Bearer token)
```

Use the configured passwords in Postman instead of its local demo password defaults. Actual video
playback is unavailable until private video storage is configured; catalog/outline testing works
without S3. Previously hard-coded SMTP credentials were replaced by environment configuration; the
prior local configuration was preserved under ignored `target/pre-railway-application.yml` for local
reference and must not be committed.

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
