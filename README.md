# Shield Mutual Insurance – Auto Claims Processing Engine

Distributed microservices system for **Shield Mutual Insurance** (OUSL Cloud Computing Group Mini-Project), built with Java 21, Spring Boot, Maven, Docker Compose, AWS RDS PostgreSQL, AWS S3, AWS SQS, and Amazon ECR.

---

## System Architecture

```mermaid
flowchart LR
    Client["Postman / Client"]

    Policy["Policy Service\n:8082 -> 8082"]
    Claim["Claim Service\n:8081 -> 8080"]
    Image["Image Service\n:8083 -> 8080"]
    Damage["Damage Assessment Service\n:8084 -> 8080"]
    Notification["Notification Service\n:8085 -> 8080"]

    RDS[("AWS RDS PostgreSQL 17.12\nshieldmutualdb\n(policies, claims, image_metadata,\ndamage_assessments, notifications)")]
    S3[("AWS S3\nshield-mutual-image-storage-mp-019610086046\n(ap-southeast-2)")]

    Client --> Policy
    Client --> Claim
    Client --> Image
    Client --> Damage
    Client --> Notification

    Claim -->|"GET /api/policies (validate policyNumber)"| Policy
    Image -->|"GET /api/claims/... (validate claimId)"| Claim
    Damage -->|"GET /api/claims/... (validate claimId)"| Claim
    Damage -->|"GET /api/images/... (verify image ref)"| Image
    Notification -->|"GET /api/claims/... (validate claimId)"| Claim

    Policy --> RDS
    Claim --> RDS
    Image --> RDS
    Damage --> RDS
    Notification --> RDS

    Image --> S3
```

---

## Microservices Overview

| # | Service | Directory | Host → Container Port | Database Table | Responsibility |
|---|---|---|---|---|---|
| 1 | **Policy Management** | `services/policy-service/` | `8082:8082` | `policies` | Manages insurance policies and policy numbers. |
| 2 | **Claim Management** | `services/claim-service/` | `8081:8080` | `claims` | Manages auto insurance claims; validates `policyNumber` via Policy Service. |
| 3 | **Image Management** | `services/image-service/` | `8083:8080` | `image_metadata` | Validates and uploads claim images to AWS S3; stores metadata in RDS; validates `claimId` via Claim Service. |
| 4 | **Damage Assessment** | `services/damage-assessment-service/` | `8084:8080` | `damage_assessments` | Stores damage assessment records, severity, and estimated costs; validates `claimId` and `imageId` references. |
| 5 | **Notification Management** | `services/notification-service/` | `8085:8080` | `notifications` | Stores and tracks claim notification records (`PENDING`, `SENT`, etc.); validates `claimId` via Claim Service. |

---

## Database Architecture

All five microservices share a single **AWS RDS PostgreSQL** instance (`shieldmutualdb` in `ap-southeast-2`, SSL required via `sslmode=require`), with each service owning its dedicated table:
- `policies` (managed with `ddl-auto: none`)
- `claims`
- `image_metadata`
- `damage_assessments`
- `notifications`

---

## Environment Variables

Copy `.env.example` to `.env` in the repository root (`.env` is git-ignored; never commit real passwords or AWS keys):

```env
DB_URL=jdbc:postgresql://shield-mutual-db.c1uc6equi3a8.ap-southeast-2.rds.amazonaws.com:5432/shieldmutualdb?sslmode=require
DB_USERNAME=shieldadmin
DB_PASSWORD=your_rds_password_here

AWS_REGION=ap-southeast-2
AWS_ACCESS_KEY_ID=your_aws_access_key_id
AWS_SECRET_ACCESS_KEY=your_aws_secret_access_key
SQS_QUEUE_URL=https://sqs.ap-southeast-2.amazonaws.com/019610086046/shield-image-processing-queue
S3_BUCKET_NAME=shield-mutual-image-storage-mp-019610086046
```

`S3_BUCKET_NAME` is optional for AWS deployments where the default bucket name is used; on EC2 the instance role supplies AWS credentials and the bucket/SQS permissions.

---

## CI/CD Pipeline (GitHub Actions + Amazon ECR)

Workflow file: `.github/workflows/maven-ci.yml`

| Job | Trigger | What it does |
|---|---|---|
| `test` (matrix × 5 services) | Push to `main`, pull request to `main`, manual | Runs Maven tests with Java 21 for all five microservices. |
| `sonarcloud` (matrix × 5 services) | When explicitly enabled; push to `main` and trusted same-repository PRs | Runs SonarCloud analysis for each service. It is skipped until the SonarCloud projects and GitHub variables/secrets below are configured. |
| `trivy-pr-scan` (matrix × 5 services) | Pull request to `main` | Builds each service image locally, scans OS/library vulnerabilities, and uploads a JSON report artifact. No AWS credentials are used. |
| `build-and-push` (matrix × 5 services) | Push to `main`, manual run on `main`, after tests and enabled SonarCloud analysis succeed | Builds and scans each image before authenticating to ECR; pushes the scanned image tagged with the commit SHA and `latest`. |

**Enable SonarCloud (one-time setup):** Create/bind five SonarCloud projects to this GitHub repository (one per microservice), create a SonarCloud token, then in GitHub repository **Settings → Secrets and variables → Actions** add:

- Secret `SONAR_TOKEN` — the SonarCloud analysis token (never commit it).
- Variables `SONAR_ENABLED=true` and `SONAR_ORGANIZATION=<your SonarCloud organization key>`.
- Variables `SONAR_PROJECT_KEY_POLICY`, `SONAR_PROJECT_KEY_CLAIM`, `SONAR_PROJECT_KEY_IMAGE`, `SONAR_PROJECT_KEY_ASSESSMENT`, `SONAR_PROJECT_KEY_NOTIFICATION` — exact project keys shown by SonarCloud for the matching service.

Until `SONAR_ENABLED` is set to `true`, the Sonar job is skipped and ECR publishing behaves as before. Once enabled, missing/invalid project configuration fails the Sonar job and prevents that run from publishing images. Sonar analysis runs after tests; the workflow does not wait on Sonar's quality-gate result.

**Trivy behavior:** Trivy scans the built container image for HIGH/CRITICAL OS and library vulnerabilities with known fixes excluded. Findings are report-only (`exit-code: 0`) initially so current deployments are not blocked by existing base-image findings; scanner execution errors still fail the job. Download the per-service `trivy-<service>-<commit-sha>` JSON artifact from the Actions run (retained for 30 days). After reviewing/fixing baseline findings, change `exit-code` to `1` to make HIGH/CRITICAL findings block ECR publishing.

- **ECR registry:** `019610086046.dkr.ecr.ap-southeast-2.amazonaws.com`
- **ECR repositories:** `shield-mutual/policy-service`, `shield-mutual/claim-service`, `shield-mutual/image-service`, `shield-mutual/damage-assessment-service`, `shield-mutual/notification-service`
- **Authentication:** GitHub Actions assumes `arn:aws:iam::019610086046:role/ShieldMutualGitHubActionsRole` through GitHub OIDC (`token.actions.githubusercontent.com`) — no long-lived AWS access keys are stored in GitHub secrets.
- **Trust scope:** only the `main` branch of `pasindu18530/shield-mutual-insurance` can assume the ECR push role; pull-request jobs run tests and Trivy only.
- **ECR image scanning:** scan-on-push remains enabled for all five repositories in addition to the CI Trivy scan.

A report-ready summary is in [`docs/security-scanning-report-update.md`](docs/security-scanning-report-update.md).

---

## Running with Docker Compose

```powershell
# Build and start all five microservices
docker compose up -d --build

# Check container status and health checks
docker compose ps

# View logs for a specific service
docker compose logs -f claim-service

# Stop all five containers
docker compose down
```

---

## Running a Single Service on a Member's PC

Each microservice folder also contains its own Windows helper so a group member can
run only their assigned service on their own device (own Docker image + own local
PostgreSQL container), without starting the other four services:

| Service | Folder | Helper | App container | Local DB container | Port | Health path |
|---|---|---|---|---|---|---|
| Policy | `services/policy-service/` | `run.bat` + `MANUAL_RUN.txt` | `shield-policy-local` | `shield-policy-db` | 8082 | `/api/policies/health` |
| Claim | `services/claim-service/` | `run.bat` + `MANUAL_RUN.txt` | `shield-claim-local` | `shield-claim-db` | 8081 | `/api/claims/health` |
| Image | `services/image-service/` | `run.bat` + `MANUAL_RUN.txt` | `shield-image-local` | `shield-image-db` | 8083 | `/api/images/health` |
| Damage Assessment | `services/damage-assessment-service/` | `run.bat` + `MANUAL_RUN.txt` | `shield-damage-assessment-local` | `shield-damage-assessment-db` | 8084 | `/api/assessments/health` |
| Notification | `services/notification-service/` | `run.bat` + `MANUAL_RUN.txt` | `shield-notification-local` | `shield-notification-db` | 8085 | `/api/notifications/health` |

Quick start inside a service folder:

```bat
run.bat start      :: build + start only this service (local DB auto-started)
run.bat status     :: container status + health URL
run.bat logs       :: last 120 log lines
run.bat stop       :: stop app container + local DB (data volume kept)
run.bat restart    :: apply .env changes
```

- On first start, `run.bat` copies `.env.example` to the service's local (git-ignored)
  `.env` and starts a dedicated `postgres:17-alpine` container on a private Docker
  network. Standalone container/image names differ from the full-stack names above,
  so they do not remove or overwrite the root `docker compose` containers.
- Default host ports are the standard service ports (8082/8081/8083/8084/8085).
  If the full stack is already using them, stop the full stack first (`run.bat stop`
  in the repository root) or set a different `HOST_PORT` in the service's `.env`.
- Cross-service URLs (`POLICY_SERVICE_URL`, `CLAIM_SERVICE_URL`, `IMAGE_SERVICE_URL`)
  default to `http://host.docker.internal:<port>` for services running on the same PC.
  For a demo where members run services on different laptops on the same network,
  point them to the other member's IP (for example `http://192.168.1.25:8081`) and
  allow the port in Windows Firewall. See each folder's `MANUAL_RUN.txt`.
- See each service's `MANUAL_RUN.txt` for environment variables, API examples,
  logs, reset steps and troubleshooting.

---

## REST API Endpoints

### 1. Policy Service (`http://localhost:8082`)
- `GET /api/policies/health`
- `GET /api/policies`
- `GET /api/policies/{id}`
- `POST /api/policies`
- `PUT /api/policies/{id}`
- `DELETE /api/policies/{id}`

### 2. Claim Service (`http://localhost:8081`)
- `GET /api/claims/health`
- `POST /api/claims`
- `GET /api/claims`
- `GET /api/claims/{id}`
- `GET /api/claims/number/{claimNumber}`
- `PUT /api/claims/{id}`
- `PATCH /api/claims/{id}/status`
- `DELETE /api/claims/{id}`

### 3. Image Service (`http://localhost:8083`)
- `GET /api/images/health`
- `POST /api/images/upload` (`multipart/form-data`: `claimId`, `file`)
- `GET /api/images/claim/{claimId}`
- `GET /api/images/{id}`

### 4. Damage Assessment Service (`http://localhost:8084`)
- `GET /api/assessments/health`
- `POST /api/assessments`
- `GET /api/assessments`
- `GET /api/assessments/{id}`
- `GET /api/assessments/claim/{claimId}`
- `PUT /api/assessments/{id}`
- `PATCH /api/assessments/{id}/status`
- `DELETE /api/assessments/{id}`

### 5. Notification Service (`http://localhost:8085`)
- `GET /api/notifications/health`
- `POST /api/notifications`
- `GET /api/notifications`
- `GET /api/notifications/{id}`
- `GET /api/notifications/claim/{claimId}`
- `PATCH /api/notifications/{id}/status`
- `DELETE /api/notifications/{id}`
