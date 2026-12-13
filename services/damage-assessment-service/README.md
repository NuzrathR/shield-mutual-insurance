# Damage Assessment Microservice (`damage-assessment-service`)

**Project:** Shield Mutual Insurance – AI-Driven Auto Claims Processing Engine  
**Module:** Member 04 – Damage Assessment Microservice  
**Branch:** `feature/damage-assessment-service`

---

## 1. Service Overview

The **Damage Assessment Microservice** manages vehicle damage assessment records for auto insurance claims in the Shield Mutual Insurance platform. It stores damage descriptions, severity classifications (`MINOR`, `MODERATE`, `SEVERE`, `TOTAL_LOSS`), estimated repair costs, assessment lifecycle statuses (`PENDING`, `IN_PROGRESS`, `COMPLETED`, `APPROVED`, `REJECTED`), and references (`claimId`, `imageId`) in a dedicated `damage_assessments` table inside the shared Amazon RDS PostgreSQL database (`shieldmutualdb`).

> **Note on Image & AI Scope:** This initial version manages damage assessment records and links to existing claims and uploaded images via `claimId` and `imageId` (such as an `image_metadata` UUID or S3 object key from `image-service`). It does **not** perform automated AI image recognition or call external paid AI services.

---

## 2. Technology Stack

- **Java:** 21
- **Framework:** Spring Boot 4.2.0 (Spring Web MVC, Spring Data JPA, Jakarta Bean Validation, Spring Boot Actuator)
- **Build Tool:** Apache Maven
- **Database:** Amazon RDS PostgreSQL (`shieldmutualdb`, table `damage_assessments`) + H2 (test scope only)
- **Containerization:** Docker (multi-stage build with `maven:3.9-eclipse-temurin-21` and `eclipse-temurin:21-jre`)
- **Testing:** JUnit 5, Mockito, Spring MockMvc, Postman

---

## 3. Project Structure

```text
services/damage-assessment-service/
├── src/
│   ├── main/
│   │   ├── java/com/shieldmutual/damage_assessment_service/
│   │   │   ├── DamageAssessmentServiceApplication.java
│   │   │   ├── config/
│   │   │   │   └── WebConfig.java
│   │   │   ├── controller/
│   │   │   │   └── DamageAssessmentController.java
│   │   │   ├── dto/
│   │   │   │   ├── AssessmentStatusUpdateRequest.java
│   │   │   │   ├── DamageAssessmentRequest.java
│   │   │   │   └── DamageAssessmentResponse.java
│   │   │   ├── entity/
│   │   │   │   ├── AssessmentStatus.java
│   │   │   │   ├── DamageAssessment.java
│   │   │   │   └── DamageSeverity.java
│   │   │   ├── exception/
│   │   │   │   ├── AssessmentNotFoundException.java
│   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   └── InvalidAssessmentDataException.java
│   │   │   ├── repository/
│   │   │   │   └── DamageAssessmentRepository.java
│   │   │   └── service/
│   │   │       └── DamageAssessmentService.java
│   │   └── resources/
│   │       └── application.yml
│   └── test/
│       ├── java/com/shieldmutual/damage_assessment_service/
│       │   ├── DamageAssessmentServiceApplicationTests.java
│       │   ├── controller/DamageAssessmentControllerTest.java
│       │   └── service/DamageAssessmentServiceTest.java
│       └── resources/
│           └── application.yml
├── postman/
│   └── damage-assessment-service.postman_collection.json
├── .dockerignore
├── .env.example
├── .gitignore
├── Dockerfile
├── pom.xml
└── README.md
```

---

## 4. Environment Variables

Never commit `.env` files or database passwords to Git. Copy `.env.example` to `.env` locally or pass environment variables at runtime:

| Variable | Required | Default | Description |
| :--- | :--- | :--- | :--- |
| `DB_URL` | No | `jdbc:postgresql://shield-mutual-db.cvo0aoskgr49.ap-southeast-2.rds.amazonaws.com:5432/shieldmutualdb?sslmode=require` | JDBC URL for shared RDS PostgreSQL |
| `DB_USERNAME` | No | `shieldadmin` | RDS PostgreSQL username |
| `DB_PASSWORD` | **Yes** | — | RDS PostgreSQL password |
| `SERVER_PORT` | No | `8080` | Internal HTTP server port |
| `JPA_DDL_AUTO` | No | `update` | Hibernate DDL strategy |
| `JPA_SHOW_SQL` | No | `true` | Log SQL statements |

---

## 5. REST API Endpoints

Base path: `/api/assessments`

| Method | Endpoint | Description | Success Status |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/assessments/health` | Service health check | `200 OK` |
| `POST` | `/api/assessments` | Create a new damage assessment | `201 Created` |
| `GET` | `/api/assessments` | List all damage assessments | `200 OK` |
| `GET` | `/api/assessments/{id}` | Get damage assessment by UUID | `200 OK` |
| `GET` | `/api/assessments/claim/{claimId}` | List damage assessments for a claim | `200 OK` |
| `PUT` | `/api/assessments/{id}` | Update assessment details | `200 OK` |
| `PATCH` | `/api/assessments/{id}/status` | Update assessment status only | `200 OK` |
| `DELETE` | `/api/assessments/{id}` | Delete a damage assessment | `200 OK` |

### Allowed Enum Values
- `damageSeverity`: `MINOR`, `MODERATE`, `SEVERE`, `TOTAL_LOSS`
- `assessmentStatus`: `PENDING`, `IN_PROGRESS`, `COMPLETED`, `APPROVED`, `REJECTED` (defaults to `PENDING` on create if omitted)

---

## 6. Running Tests

Run unit, MockMvc, and H2 integration tests using Java 21:

```powershell
cd services/damage-assessment-service
mvn test
```

If Java 21 is not installed locally, run the tests using the official Maven Java 21 Docker image:

```powershell
docker run --rm -v "${PWD}/services/damage-assessment-service:/app" -w /app maven:3.9-eclipse-temurin-21 mvn test
```

---

## 7. Docker Build & Run

Build the image from `services/damage-assessment-service`:

```powershell
cd services/damage-assessment-service
docker build -t shield-damage-assessment-service:1.0 .
```

Run the container (mapping host port `8084` to container port `8080` so all five group microservices can run simultaneously):

```powershell
docker run -d `
  --name shield-damage-assessment-container `
  -p 8084:8080 `
  -e DB_PASSWORD="your_rds_password_here" `
  shield-damage-assessment-service:1.0
```

Verify health endpoint:

```text
GET http://localhost:8084/api/assessments/health
```

Import [damage-assessment-service.postman_collection.json](postman/damage-assessment-service.postman_collection.json) into Postman to test all 8 endpoints.
