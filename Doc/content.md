# Clinical Rule Engine (CRE)

A backend-only, metadata-driven **Clinical Rule Engine** built with:

> **Java 21 · Spring Boot 3 · PostgreSQL · Apache Kafka (KRaft) · Maven · Lombok · Swagger/OpenAPI · Docker**

---

## Table of Contents
1. [Architecture Overview](#architecture-overview)
2. [Project Structure](#project-structure)
3. [Prerequisites](#prerequisites)
4. [How to Run the Project](#how-to-run-the-project)
5. [Verify Everything is Running](#verify-everything-is-running)
6. [API Reference & Testing](#api-reference--testing)
7. [End-to-End Workflow Walkthrough](#end-to-end-workflow-walkthrough)
8. [Running Unit Tests](#running-unit-tests)
9. [Stopping the Project](#stopping-the-project)
10. [Design Decisions](#design-decisions)
11. [Extending the Engine](#extending-the-engine)

---

## Architecture Overview

```
Admin APIs (Criteria / Rules)
        ↓
   PostgreSQL
(Rules, Criteria, Actions)

Patient Event REST API
        ↓
  Kafka Producer
        ↓
  Kafka Topic: patient-events
        ↓
  Kafka Consumer  ←── Retry (3x) + DLT on exhaustion
        ↓
Rule Evaluation Engine  ←── Strategy Pattern per operator
        ↓
  Action Executor
        ↓
  triggered_actions (PostgreSQL)
        ↓
  AuditLog (PostgreSQL)
```

### Where Everything Runs

**Everything runs inside Docker.** There are 4 containers:

| Container | What it is | Port |
|---|---|---|
| `cre-postgres` | PostgreSQL database | 5432 |
| `cre-kafka` | Apache Kafka (KRaft, no Zookeeper) | 9092 |
| `cre-app` | Your Spring Boot application | 8080 |
| `cre-kafka-ui` | Kafka UI (browser dashboard) | 8090 |

You do **not** run `java -jar` manually. Docker builds and runs the Spring Boot app for you via the `Dockerfile`.

### Key Design Patterns

| Pattern | Where Used |
|---|---|
| Strategy | `OperatorStrategyRegistry` — one class per operator, zero if/else |
| Repository | Spring Data JPA repositories per aggregate |
| DTO / Mapper | Strict separation between API layer and entity layer |
| Event-Driven | Kafka decouples HTTP request from rule processing |

---

## Project Structure

```
clinical-rule-engine/
├── docker-compose.yml                  ← starts all 4 containers
├── Dockerfile                          ← builds the Spring Boot app image
├── pom.xml
├── src/
│   └── main/
│       ├── java/com/cre/
│       │   ├── ClinicalRuleEngineApplication.java
│       │   ├── audit/AuditService.java
│       │   ├── config/
│       │   │   ├── KafkaConfig.java
│       │   │   └── OpenApiConfig.java
│       │   ├── controller/
│       │   │   ├── AuditController.java
│       │   │   ├── CriteriaController.java
│       │   │   ├── EventController.java
│       │   │   └── RuleController.java
│       │   ├── dto/
│       │   │   ├── PatientEventMessage.java
│       │   │   ├── request/
│       │   │   └── response/
│       │   ├── entity/
│       │   │   ├── AuditLog.java
│       │   │   ├── Criteria.java
│       │   │   ├── PatientEvent.java
│       │   │   ├── Rule.java
│       │   │   ├── RuleAction.java
│       │   │   ├── RuleCondition.java
│       │   │   └── TriggeredAction.java
│       │   ├── exception/GlobalExceptionHandler.java
│       │   ├── kafka/
│       │   │   ├── consumer/PatientEventConsumer.java
│       │   │   └── producer/PatientEventProducer.java
│       │   ├── repository/
│       │   ├── ruleengine/
│       │   │   ├── engine/
│       │   │   │   ├── ActionExecutor.java
│       │   │   │   └── RuleEvaluationEngine.java
│       │   │   └── strategy/
│       │   │       ├── OperatorStrategy.java
│       │   │       └── OperatorStrategyRegistry.java
│       │   └── service/
│       └── resources/
│           ├── application.yml         ← app config (uses container hostnames)
│           └── schema.sql              ← DB schema + sample seed data
└── src/test/                           ← unit tests (H2 + embedded Kafka)
```

---

## Prerequisites

Install these before you begin:

| Tool | Download |
|---|---|
| **Docker Desktop** | https://www.docker.com/products/docker-desktop |
| **Maven** | https://maven.apache.org/download.cgi (or use IntelliJ's bundled Maven) |
| **Java 21** | https://adoptium.net |

Verify your installs:
```bash
docker --version       # Docker version 24+
mvn --version          # Apache Maven 3.9+
java --version         # openjdk 21
```

---

## How to Run the Project

### Step 1 — Clean up any previous attempts

If you've tried running this before and hit errors, clean everything first:

```bash
docker-compose down -v
docker system prune -f
```

> The `-v` flag removes old database volumes so you start with a fresh database.

---

### Step 2 — Build the Spring Boot JAR

Docker needs a compiled JAR to build the app image. Run this once from the project root folder:

```bash
mvn clean package -DskipTests
```

This creates `target/clinical-rule-engine-1.0.0.jar`.

---

### Step 3 — Start everything with one command

```bash
docker-compose up --build
```

This will:
1. Build the Spring Boot Docker image from the `Dockerfile`
2. Start PostgreSQL and wait for it to be healthy
3. Start Kafka (KRaft mode) and wait for it to be healthy
4. Start the Spring Boot app
5. Start Kafka UI

**Leave this terminal open** — you'll see all logs here.

Expected output after ~60–90 seconds:
```
cre-app  | Started ClinicalRuleEngineApplication in 8.3 seconds
```

> **Note:** The first run downloads Docker images (~500MB). Subsequent runs are fast.

---

### Step 4 — Open a second terminal for testing

Keep the first terminal (with `docker-compose up`) running. Open a **new terminal** for running curl commands.

---

## Verify Everything is Running

Open these in your browser after Step 3:

| URL | What you should see |
|---|---|
| http://localhost:8080/swagger-ui.html | Swagger API documentation |
| http://localhost:8090 | Kafka UI — shows `local-kraft` cluster |

In Kafka UI, click the cluster name → **Topics**. You should see:
- `patient-events`
- `audit-events`
- `patient-events.DLT`

These are created automatically when the Spring Boot app starts.

---

## API Reference & Testing

### Criteria Management

#### List all criteria (seed data is already loaded)
```bash
curl http://localhost:8080/api/v1/criteria
```

#### Create a new criterion
```bash
curl -X POST http://localhost:8080/api/v1/criteria \
  -H "Content-Type: application/json" \
  -d '{
    "name": "BMI < 18",
    "description": "Underweight BMI",
    "fieldName": "bmi",
    "operator": "LESS_THAN",
    "dataType": "NUMBER",
    "value": "18"
  }'
```

**Supported operators:** `EQUALS` `NOT_EQUALS` `GREATER_THAN` `LESS_THAN` `GREATER_THAN_EQUAL` `LESS_THAN_EQUAL` `BETWEEN`

For `BETWEEN`, add `"value2"`:
```json
{ "operator": "BETWEEN", "value": "18", "value2": "75" }
```

**Supported data types:** `NUMBER` `STRING` `BOOLEAN`

---

### Rule Management

#### List all rules
```bash
curl http://localhost:8080/api/v1/rules
```

#### Create a rule
```bash
curl -X POST http://localhost:8080/api/v1/rules \
  -H "Content-Type: application/json" \
  -d '{
    "name": "My Custom Rule",
    "logicType": "AND",
    "eventType": "VITALS",
    "priority": 5,
    "criteriaIds": [1, 2],
    "actions": [
      { "actionType": "ADD_CPT_CODE", "actionValue": "3077F" },
      { "actionType": "CREATE_ALERT", "actionValue": "High BP detected" }
    ]
  }'
```

> Rules are created **inactive** by default. You must activate them.

**Supported action types:** `ADD_CPT_CODE` `ADD_ICD_CODE` `CREATE_ALERT` `CREATE_REFERRAL`

**Supported logic types:** `AND` (all conditions must match) `OR` (any condition must match)

#### Activate a rule
```bash
curl -X PATCH http://localhost:8080/api/v1/rules/1/activate
```

#### Deactivate a rule
```bash
curl -X PATCH http://localhost:8080/api/v1/rules/1/deactivate
```

---

### Patient Event APIs

#### Submit Vitals
```bash
curl -X POST http://localhost:8080/api/v1/events/vitals \
  -H "Content-Type: application/json" \
  -d '{
    "patientId": "PATIENT-001",
    "data": {
      "age": 45,
      "systolicBP": 155,
      "diastolicBP": 92,
      "heartRate": 78,
      "bmi": 27.5
    }
  }'
```

#### Submit Lab Result
```bash
curl -X POST http://localhost:8080/api/v1/events/labs \
  -H "Content-Type: application/json" \
  -d '{
    "patientId": "PATIENT-001",
    "data": {
      "age": 52,
      "hba1c": 10.2,
      "glucose": 240
    }
  }'
```

#### Submit Medication
```bash
curl -X POST http://localhost:8080/api/v1/events/medications \
  -H "Content-Type: application/json" \
  -d '{
    "patientId": "PATIENT-001",
    "data": {
      "medicationName": "Metformin",
      "dosage": "500mg",
      "frequency": "BID"
    }
  }'
```

#### Submit Encounter
```bash
curl -X POST http://localhost:8080/api/v1/events/encounters \
  -H "Content-Type: application/json" \
  -d '{
    "patientId": "PATIENT-001",
    "data": {
      "age": 62,
      "encounterType": "OUTPATIENT",
      "diagnosis": "Hypertension"
    }
  }'
```

---

### Audit APIs

#### Get all audit logs
```bash
curl "http://localhost:8080/api/v1/audit/logs?page=0&size=20"
```

#### Get audit logs for a specific patient
```bash
curl http://localhost:8080/api/v1/audit/logs/patient/PATIENT-001
```

#### Get all triggered actions
```bash
curl "http://localhost:8080/api/v1/audit/actions?page=0&size=20"
```

#### Get triggered actions for a specific patient
```bash
curl http://localhost:8080/api/v1/audit/actions/patient/PATIENT-001
```

---

## End-to-End Workflow Walkthrough

The database is pre-loaded with two rules when the app starts:

| Rule | Event Type | Conditions | Actions |
|---|---|---|---|
| Hypertension CPT Rule | VITALS | Age 18–75 AND SystolicBP ≥ 140 | ADD_CPT_CODE: 3077F |
| Diabetic High HbA1c Alert | LAB_RESULT | Age 18–75 AND HbA1c > 9 | CREATE_ALERT + ADD_ICD_CODE: E11.65 |

### Test 1 — Event that MATCHES the hypertension rule

```bash
# Submit the event
curl -X POST http://localhost:8080/api/v1/events/vitals \
  -H "Content-Type: application/json" \
  -d '{"patientId":"P001","data":{"age":45,"systolicBP":155}}'
```

Wait 2–3 seconds for Kafka to process it, then:

```bash
# Check triggered actions
curl http://localhost:8080/api/v1/audit/actions/patient/P001
```

**Expected:** `actionType: "ADD_CPT_CODE"`, `actionValue: "3077F"`

```bash
# Check audit log
curl http://localhost:8080/api/v1/audit/logs/patient/P001
```

**Expected:** `rulesMatched: 1`, `actionsFired: 1`, `matchedRules: "Hypertension CPT Rule"`

---

### Test 2 — Event that does NOT match (age 80 is outside 18–75)

```bash
curl -X POST http://localhost:8080/api/v1/events/vitals \
  -H "Content-Type: application/json" \
  -d '{"patientId":"P002","data":{"age":80,"systolicBP":160}}'
```

```bash
curl http://localhost:8080/api/v1/audit/logs/patient/P002
```

**Expected:** `rulesMatched: 0`, `actionsFired: 0`

---

### Test 3 — Lab result that MATCHES the HbA1c rule

```bash
curl -X POST http://localhost:8080/api/v1/events/labs \
  -H "Content-Type: application/json" \
  -d '{"patientId":"P003","data":{"age":52,"hba1c":10.2}}'
```

```bash
curl http://localhost:8080/api/v1/audit/actions/patient/P003
```

**Expected:** Two actions — `CREATE_ALERT` and `ADD_ICD_CODE` (E11.65)

---

### Using Postman Instead of curl

Import `CRE-Postman-Collection.json` (included in the project root) into Postman. It has all requests pre-configured with test scripts.

---

## Running Unit Tests

Unit tests use H2 in-memory database and embedded Kafka. **No Docker needed** for tests.

```bash
mvn test
```

Run a specific test class:
```bash
mvn test -Dtest=RuleEvaluationEngineTest
mvn test -Dtest=OperatorStrategyRegistryTest
mvn test -Dtest=CriteriaServiceTest
mvn test -Dtest=RuleServiceTest
mvn test -Dtest=EventServiceTest
mvn test -Dtest=ActionExecutorTest
mvn test -Dtest=AuditServiceTest
```

| Test Class | What it covers |
|---|---|
| `OperatorStrategyRegistryTest` | All 7 operators, edge cases, BETWEEN bounds |
| `RuleEvaluationEngineTest` | AND/OR logic, missing fields, no active rules |
| `ActionExecutorTest` | Multi-action execution, DB persistence |
| `CriteriaServiceTest` | Create, update, duplicate detection, not-found |
| `RuleServiceTest` | Create, activate, deactivate, error paths |
| `EventServiceTest` | All 4 event types, unique IDs, Kafka publish |
| `AuditServiceTest` | Audit log and triggered action queries |

---

## Stopping the Project

```bash
# Stop containers but keep the database volume (data is preserved)
docker-compose down

# Stop containers AND wipe the database (fresh start next time)
docker-compose down -v
```

---

## Design Decisions

### 1. Metadata-Driven Rules
Rules and criteria live entirely in PostgreSQL. Adding a new clinical rule is a database/API operation — no Java code change required.

### 2. Strategy Pattern for Operators
Each comparison operator (`EQUALS`, `BETWEEN`, etc.) is an isolated class implementing `OperatorStrategy`. The registry maps operators to strategies — no if/else chains anywhere.

### 3. Kafka for Decoupling
The REST endpoint returns immediately after publishing to Kafka (status: `PUBLISHED`). Rule evaluation happens asynchronously in the consumer. This means:
- API response time is not affected by rule complexity
- The consumer can be scaled independently
- Failed events retry 3 times then land in the Dead Letter Topic (`patient-events.DLT`)

### 4. KRaft Mode (No Zookeeper)
Kafka runs in KRaft mode — the modern approach where Kafka manages its own metadata without Zookeeper. Simpler to run, one fewer container.

### 5. Full Audit Trail
Every processed event generates one `audit_log` row. Failed events (exhausted retries, DLT) are also recorded with `status: FAILED`.

---

## Extending the Engine

### Add a New Operator (e.g. `CONTAINS`)
1. Add `CONTAINS` to `Criteria.Operator` enum
2. Add inner class in `OperatorStrategyRegistry`: `strategies.put(Criteria.Operator.CONTAINS, new ContainsStrategy())`

### Add a New Action Type (e.g. `SEND_NOTIFICATION`)
1. Add `SEND_NOTIFICATION` to `RuleAction.ActionType` enum
2. Add a new `case` in `ActionExecutor.dispatchAction()`

### Add a New Event Type (e.g. `IMAGING`)
1. Add endpoint in `EventController`: `POST /api/v1/events/imaging`
2. Add `submitImaging()` in `EventService` calling `submit("IMAGING", req)`
3. Create rules with `eventType: "IMAGING"` via the Rule API