# Distributed Job Scheduler

A fault-tolerant, distributed job scheduling system with priority-based execution, automatic retries, dead-letter handling, and leader election. Built with Java Spring Boot, PostgreSQL, Redis, and a React dashboard.

---

## Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Core Components](#core-components)
- [Data Models](#data-models)
- [API Reference](#api-reference)
- [Configuration](#configuration)
- [Getting Started](#getting-started)
- [Development Guide](#development-guide)
- [MVP Checklist](#mvp-checklist)
- [Roadmap](#roadmap)

---

## Overview

This system allows clients to submit jobs with a scheduled time, priority, and retry policy. A scheduler service continuously polls for due jobs and pushes them onto a Redis queue. Worker nodes compete to pick up jobs and execute them. If a job fails, it is retried up to a configured maximum; after exhausting retries, it is moved to a dead-letter queue for inspection.

Only one scheduler instance is active at a time, enforced through leader election via Redis. This prevents duplicate job dispatching in a multi-instance deployment.

### What makes it interesting

- **Fault tolerance** — workers crash without losing jobs; missed heartbeats trigger reassignment
- **Worker coordination** — workers register, heartbeat, and deregister; the scheduler tracks liveness
- **Retry + dead-letter** — configurable retry count and backoff; permanent failures land in DLQ
- **Leader election** — only one scheduler dispatches at a time, using a Redis-backed distributed lock
- **Priority queues** — high-priority jobs skip ahead of low-priority ones in the queue
- **Observability** — React dashboard shows live job states, worker health, and queue depth

---

## Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                          Clients                                 │
│              (REST API / React Dashboard)                        │
└──────────────────────────┬──────────────────────────────────────┘
                           │ HTTP
                           ▼
┌──────────────────────────────────────────────────────────────────┐
│                      Job API Service                             │
│          (Spring Boot — CRUD, validation, status polling)        │
└────────────┬──────────────────────────────┬─────────────────────┘
             │ Read/Write                   │ Publish events
             ▼                              ▼
     ┌───────────────┐            ┌──────────────────┐
     │  PostgreSQL   │            │      Redis        │
     │  (jobs table, │◄──────────►│  (job queue,      │
     │   workers,    │            │   leader lock,    │
     │   DLQ, audit) │            │   worker registry)│
     └───────┬───────┘            └──────────┬───────┘
             │                               │
             ▼                               ▼
┌────────────────────────┐     ┌─────────────────────────────────┐
│   Scheduler Service    │────►│          Redis Queue             │
│  (polls due jobs,      │     │  (priority sorted set per tier) │
│   leader election,     │     └──────────────┬──────────────────┘
│   retry management)    │                    │ BRPOP / BLPOP
└────────────────────────┘                    ▼
                              ┌───────────────────────────────────┐
                              │          Worker Nodes             │
                              │  (pull jobs, execute, heartbeat,  │
                              │   report success / failure)       │
                              └───────────────────────────────────┘
```

### Key Flows

**Job Submission**
1. Client POSTs job to API → saved to PostgreSQL with status `PENDING`

**Scheduling Loop** *(runs only on leader instance, every N seconds)*
1. Acquire Redis distributed lock (leader election)
2. Query PostgreSQL for jobs where `scheduled_at <= NOW()` and `status = PENDING`
3. Sort by priority; push job IDs onto Redis sorted set / list
4. Update job status to `QUEUED`

**Worker Execution**
1. Worker blocks on Redis queue (`BRPOP`)
2. Marks job `RUNNING`, records `worker_id` and `started_at`
3. Executes job payload
4. On success → marks `COMPLETED`
5. On failure → increments `attempt_count`; if below max retries → back to `PENDING` with backoff delay; else → `DEAD`

**Leader Election**
1. Each scheduler instance attempts `SET scheduler:leader <instance_id> NX EX <ttl>`
2. Winner holds the lock and renews it every `ttl/2` seconds
3. If the leader dies, the lock expires and another instance wins

---

## Tech Stack

| Layer | Technology | Purpose |
|---|---|---|
| Backend API | Java 21, Spring Boot 3.x | REST API, scheduling logic, worker coordination |
| Database | PostgreSQL 16 | Persistent job store, audit log, DLQ |
| Cache / Queue | Redis 7 | Job queue, leader election lock, worker registry |
| Frontend | React 18, Vite, TailwindCSS | Dashboard for jobs, workers, queue depth |
| Containerization | Docker, Docker Compose | Local dev and deployment |
| ORM | Spring Data JPA / Hibernate | Database access |
| Migration | Flyway | Schema versioning |
| Build | Maven | Java build tool |

---

## Project Structure

```
distributed-job-scheduler/
│
├── docker-compose.yml              # PostgreSQL + Redis + all services
├── .env.example                    # Environment variable template
│
├── job-api/                        # Spring Boot — REST API service
│   ├── src/main/java/com/scheduler/api/
│   │   ├── controller/
│   │   │   └── JobController.java
│   │   ├── service/
│   │   │   └── JobService.java
│   │   ├── model/
│   │   │   ├── Job.java
│   │   │   └── Worker.java
│   │   ├── repository/
│   │   │   ├── JobRepository.java
│   │   │   └── WorkerRepository.java
│   │   ├── dto/
│   │   │   ├── CreateJobRequest.java
│   │   │   └── JobResponse.java
│   │   └── config/
│   │       └── RedisConfig.java
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── db/migration/
│   │       ├── V1__create_jobs_table.sql
│   │       ├── V2__create_workers_table.sql
│   │       └── V3__create_dead_letter_table.sql
│   └── Dockerfile
│
├── scheduler-service/              # Spring Boot — Scheduler + leader election
│   ├── src/main/java/com/scheduler/core/
│   │   ├── SchedulerRunner.java    # @Scheduled polling loop
│   │   ├── LeaderElection.java     # Redis SET NX EX lock
│   │   ├── JobDispatcher.java      # Pushes due jobs to Redis queue
│   │   └── RetryManager.java       # Backoff + dead-letter logic
│   └── Dockerfile
│
├── worker-service/                 # Spring Boot — Worker node
│   ├── src/main/java/com/scheduler/worker/
│   │   ├── WorkerNode.java         # BRPOP loop, execution
│   │   ├── HeartbeatService.java   # Periodic Redis heartbeat
│   │   ├── JobExecutor.java        # Pluggable execution logic
│   │   └── WorkerRegistry.java     # Self-registration on startup
│   └── Dockerfile
│
└── dashboard/                      # React frontend
    ├── src/
    │   ├── pages/
    │   │   ├── JobsPage.tsx         # Job list, create, filter by status
    │   │   ├── WorkersPage.tsx      # Worker health, liveness indicators
    │   │   └── DeadLetterPage.tsx   # DLQ inspection and requeue
    │   ├── components/
    │   │   ├── JobCard.tsx
    │   │   ├── StatusBadge.tsx
    │   │   ├── QueueDepthChart.tsx
    │   │   └── WorkerTable.tsx
    │   └── api/
    │       └── client.ts            # Axios API client
    ├── vite.config.ts
    └── Dockerfile
```

---

## Core Components

### Job API (`job-api`)

Exposes REST endpoints for creating, reading, cancelling, and re-queuing jobs. Validates incoming requests and persists jobs to PostgreSQL. Also serves as the data source for the React dashboard.

### Scheduler Service (`scheduler-service`)

Runs a polling loop (default: every 5 seconds). Before each cycle, it tries to acquire the Redis leader lock. If it wins, it queries PostgreSQL for due jobs and pushes them onto the Redis priority queue. On lock loss (e.g., instance restart), another instance takes over within one TTL window.

### Worker Service (`worker-service`)

Stateless nodes that block on the Redis queue. Each worker registers itself in PostgreSQL on startup and sends a heartbeat to Redis every 10 seconds. The scheduler monitors heartbeat timestamps and reassigns jobs from workers that go silent. Multiple worker instances can be scaled horizontally via Docker Compose `replicas`.

### Redis Queue Design

Jobs are stored in a **sorted set** keyed by priority tier:

```
jobs:queue:HIGH    → sorted set, score = scheduled_at epoch ms
jobs:queue:NORMAL  → sorted set
jobs:queue:LOW     → sorted set
```

The scheduler uses `ZADD` to enqueue and workers use `ZPOPMIN` (or a Lua script for atomic pop-and-lock) to dequeue.

### Leader Election

```
Key:   scheduler:leader
Value: <instance-uuid>
TTL:   30 seconds
```

Each scheduler instance races with `SET scheduler:leader <uuid> NX EX 30`. The winner renews every 15 seconds. Losers poll and wait. This is the Redis "single-instance" lock pattern — sufficient for MVP; Redlock can be introduced later for multi-Redis setups.

---

## Data Models

### `jobs` table

```sql
CREATE TABLE jobs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(255) NOT NULL,
    payload         JSONB,
    status          VARCHAR(50)  NOT NULL DEFAULT 'PENDING',
    -- PENDING | QUEUED | RUNNING | COMPLETED | FAILED | DEAD
    priority        VARCHAR(20)  NOT NULL DEFAULT 'NORMAL',
    -- LOW | NORMAL | HIGH | CRITICAL
    scheduled_at    TIMESTAMPTZ  NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    started_at      TIMESTAMPTZ,
    completed_at    TIMESTAMPTZ,
    worker_id       UUID,
    attempt_count   INT          NOT NULL DEFAULT 0,
    max_attempts    INT          NOT NULL DEFAULT 3,
    last_error      TEXT,
    next_retry_at   TIMESTAMPTZ
);

CREATE INDEX idx_jobs_status_scheduled ON jobs (status, scheduled_at);
CREATE INDEX idx_jobs_worker ON jobs (worker_id);
```

### `workers` table

```sql
CREATE TABLE workers (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hostname        VARCHAR(255) NOT NULL,
    status          VARCHAR(50)  NOT NULL DEFAULT 'ACTIVE',
    registered_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    last_heartbeat  TIMESTAMPTZ
);
```

### `dead_letter_jobs` table

```sql
CREATE TABLE dead_letter_jobs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    original_job_id UUID NOT NULL,
    payload         JSONB,
    failure_reason  TEXT,
    failed_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

---

## API Reference

### Jobs

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/v1/jobs` | Create a new job |
| `GET` | `/api/v1/jobs` | List all jobs (filterable by status, priority) |
| `GET` | `/api/v1/jobs/{id}` | Get job by ID |
| `DELETE` | `/api/v1/jobs/{id}` | Cancel a pending job |
| `POST` | `/api/v1/jobs/{id}/requeue` | Move a DEAD job back to PENDING |

**Create Job — Request Body**
```json
{
  "name": "send-invoice-email",
  "payload": {
    "invoiceId": "inv_123",
    "recipientEmail": "user@example.com"
  },
  "priority": "HIGH",
  "scheduledAt": "2025-06-01T10:00:00Z",
  "maxAttempts": 5
}
```

**Job Response**
```json
{
  "id": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
  "name": "send-invoice-email",
  "status": "PENDING",
  "priority": "HIGH",
  "scheduledAt": "2025-06-01T10:00:00Z",
  "attemptCount": 0,
  "maxAttempts": 5,
  "createdAt": "2025-05-20T08:30:00Z"
}
```

### Workers

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/v1/workers` | List all registered workers and their status |

### Metrics

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/v1/metrics/queue-depth` | Redis queue depth per priority tier |
| `GET` | `/api/v1/metrics/job-stats` | Count of jobs by status |

---

## Configuration

Copy `.env.example` to `.env` and adjust as needed.

```env
# PostgreSQL
POSTGRES_HOST=localhost
POSTGRES_PORT=5432
POSTGRES_DB=jobscheduler
POSTGRES_USER=scheduler
POSTGRES_PASSWORD=secret

# Redis
REDIS_HOST=localhost
REDIS_PORT=6379

# Scheduler
SCHEDULER_POLL_INTERVAL_MS=5000
SCHEDULER_LEADER_TTL_SECONDS=30
SCHEDULER_LEADER_RENEW_INTERVAL_MS=15000
SCHEDULER_BATCH_SIZE=100

# Worker
WORKER_HEARTBEAT_INTERVAL_MS=10000
WORKER_HEARTBEAT_TTL_SECONDS=30
WORKER_CONCURRENCY=4

# Retry
RETRY_BACKOFF_BASE_SECONDS=10
RETRY_BACKOFF_MULTIPLIER=2
# Delay formula: base * multiplier^attempt  (10s, 20s, 40s, ...)
```

---

## Getting Started

### Prerequisites

- Docker and Docker Compose
- Java 21+
- Node.js 20+ (for dashboard development)
- Maven 3.9+

### Run everything with Docker Compose

```bash
git clone https://github.com/your-org/distributed-job-scheduler.git
cd distributed-job-scheduler

cp .env.example .env

docker-compose up --build
```

Services will be available at:

| Service | URL |
|---|---|
| Job API | http://localhost:8080 |
| Scheduler Service | http://localhost:8081 (internal) |
| Worker Service | http://localhost:8082 (internal) |
| React Dashboard | http://localhost:3000 |
| PostgreSQL | localhost:5432 |
| Redis | localhost:6379 |

### Scale workers horizontally

```bash
docker-compose up --scale worker-service=3
```

### Run services individually (development)

```bash
# Start infrastructure only
docker-compose up postgres redis

# Run API
cd job-api && mvn spring-boot:run

# Run Scheduler
cd scheduler-service && mvn spring-boot:run

# Run Worker
cd worker-service && mvn spring-boot:run

# Run Dashboard
cd dashboard && npm install && npm run dev
```

---

## Development Guide

### Adding a new job type

Job execution logic lives in `worker-service/src/main/java/com/scheduler/worker/JobExecutor.java`. The `execute(Job job)` method dispatches based on `job.getName()`. To add a new type:

1. Add a handler method in `JobExecutor`
2. Register it in the dispatch map
3. Add any new payload fields to the `payload` JSONB column (no schema change needed)

### Retry backoff

Retry delay is computed as:

```
delay = RETRY_BACKOFF_BASE_SECONDS * (RETRY_BACKOFF_MULTIPLIER ^ attemptCount)
```

`next_retry_at` is set on the job record. The scheduler only picks up jobs where `scheduled_at <= NOW()` OR `next_retry_at <= NOW()`, so retries naturally wait their turn.

### Dead-letter requeue

From the dashboard or via API (`POST /api/v1/jobs/{id}/requeue`), a DEAD job has its status reset to PENDING and `attempt_count` cleared. It re-enters the normal scheduling flow.

### Running tests

```bash
# Unit + integration tests (requires Docker for Testcontainers)
mvn test

# Dashboard tests
cd dashboard && npm test
```

---

## MVP Checklist

- [ ] `POST /api/v1/jobs` — create and persist a job
- [ ] Scheduler polls PostgreSQL for due jobs every N seconds
- [ ] Due jobs pushed to Redis priority queue
- [ ] Worker pulls job from queue and executes
- [ ] Job marked `COMPLETED` on success
- [ ] Job marked `FAILED` on exception; retry scheduled with backoff
- [ ] Jobs exceeding `maxAttempts` moved to `DEAD` / dead-letter table
- [ ] Leader election — only one scheduler dispatches at a time
- [ ] Worker heartbeat — scheduler detects and reassigns stale jobs
- [ ] React dashboard — list jobs, filter by status, show worker health

---

## Roadmap

**Phase 2 — Reliability**
- Redlock multi-instance leader election
- Transactional outbox pattern (avoid lost jobs on scheduler crash between DB write and Redis push)
- Job deduplication by idempotency key
- Webhook callbacks on job completion / failure

**Phase 3 — Observability**
- Prometheus metrics endpoint + Grafana dashboards
- Structured JSON logging with correlation IDs
- Distributed tracing via OpenTelemetry

**Phase 4 — Advanced Scheduling**
- Cron-style recurring jobs
- Job chaining / DAG dependencies
- Rate limiting per job type
- Tenant isolation (multi-tenant job namespacing)

---

## License

MIT