# kukdoo-koo: Phase 1 Architecture and Implementation Plan

Status: **Approved 2026-12-31.** Phases 2 (project setup) and 3 (core task management) are complete. Decisions made along the way are marked *(Phase 2)* or *(Phase 3)*.
Date: 2026-12-31

Contents:
1. [System architecture](#1-system-architecture)
2. [Architecture diagram](#2-architecture-diagram)
3. [Database ER diagram and schema](#3-database-er-diagram-and-schema)
4. [Technology and dependency list (all free)](#4-technology-and-dependency-list)
5. [API design](#5-api-design)
6. [Notification architecture](#6-notification-architecture)
7. [Voice recognition architecture](#7-voice-recognition-architecture)
8. [PWA and offline architecture](#8-pwa-and-offline-architecture)
9. [Project folder structure](#9-project-folder-structure)
10. [Development roadmap](#10-development-roadmap)
11. [Branding](#11-branding)
12. [Known limitations (honest list)](#12-known-limitations)
13. [Decisions needing your input](#13-decisions-needing-your-input)

---

## 1. System architecture

Three tiers, all running on your machine:

| Tier | Responsibility |
|---|---|
| **Angular PWA** (browser or installed app) | UI, quick capture, voice capture (Web Speech API), rule-based text parsing, IndexedDB cache and offline outbox, service worker (app-shell cache and push display) |
| **Spring Boot API** (`localhost:8080`) | REST API, validation, business rules, the **scheduler** (reminders, briefing, follow-ups, recurrence generation), Web Push sending (VAPID), auth |
| **Oracle Database Free** (container, `localhost:1521`) | System of record, schema `KUKDOO_KOO`, migrations via Flyway |

### Key design principles

1. **The backend owns time.** Every reminder, briefing and follow-up is decided by the backend scheduler and delivered by Web Push. Frontend timers are only a convenience while the app is open (showing the in-app follow-up dialog, for example).
2. **Overdue is derived, never stored.** `PENDING` plus a due time in the past means overdue. It is computed in queries and services.
3. **Idempotent everything.** Clients generate task IDs (UUIDs), so offline creates can be replayed safely. Notifications carry a unique **dedup key** enforced by a DB unique constraint, which makes duplicate sends structurally impossible.
4. **Deterministic "smart" logic.** Briefing ranking and the voice parser are pure, rule-based and unit-testable. No AI services.
5. **Clock injection.** The backend uses an injected `java.time.Clock` and the frontend uses an injectable clock, so time-based behaviour can be tested deterministically.
6. **Single user now, multi-user ready.** Every row carries `USER_ID` and every query is scoped by the authenticated user. Only one account is seeded.
7. **Feature-first modules** on both sides (task, inbox, reminder, briefing and so on). Controllers stay thin and services hold the rules.

### Task lifecycle

```mermaid
stateDiagram-v2
    [*] --> INBOX: quick capture
    [*] --> PENDING: create with details
    INBOX --> PENDING: organise (title/date/priority…)
    INBOX --> CANCELLED: discard
    PENDING --> COMPLETED: complete
    PENDING --> NOT_REQUIRED: not required (+reason)
    PENDING --> CANCELLED: cancel (+reason)
    PENDING --> PENDING: reschedule / still pending
    COMPLETED --> PENDING: reopen
    NOT_REQUIRED --> PENDING: reopen
    CANCELLED --> PENDING: reopen
```

Derived conditions (not statuses), all evaluated in the user's timezone:

| Condition | Rule |
|---|---|
| **Overdue** | `PENDING` and has a time and `DUE_AT_UTC < now`; **or** date-only with policy `END_OF_DAY` and `SCHEDULED_DATE < today` |
| **Carried forward** | `PENDING`, date-only, `SCHEDULED_DATE < today`, policy `CARRY_FORWARD` (the default). Shown in Today with a "from Mon" badge, not as overdue |
| **Repeatedly postponed** | `POSTPONE_COUNT >= threshold` (default 3, configurable) |
| **Needs attention** | overdue, carried forward, repeatedly postponed, a follow-up waiting for an answer, or Critical/High with no date |
| **Unscheduled ("someday")** | `PENDING` without a date. Allowed; appears in My Tasks |

---

## 2. Architecture diagram

```mermaid
flowchart LR
  subgraph Device["Browser / installed PWA"]
    UI["Angular app<br/>(Angular Material, signals)"]
    SR["Web Speech API<br/>(browser-native)"]
    PARSER["Task text parser<br/>(chrono-node + rules)"]
    IDB[("IndexedDB (Dexie)<br/>cache + outbox")]
    SW["Service Worker (ngsw)<br/>app shell cache, push display"]
  end

  subgraph Host["Your machine"]
    API["Spring Boot REST API<br/>/api/v1"]
    SCHED["Scheduler (@Scheduled, 1 min tick)<br/>reminders, briefing, follow-ups, recurrence"]
    PUSH["Web Push sender (VAPID)"]
    DB[("Oracle Database Free<br/>schema KUKDOO_KOO")]
  end

  PS["Browser push service<br/>(Google FCM / Mozilla / Apple)<br/>free, operated by browser vendor"]

  UI --> SR --> PARSER --> UI
  UI <--> IDB
  UI -- "JSON over HTTP(S)<br/>session cookie + CSRF" --> API
  API <--> DB
  SCHED <--> DB
  SCHED --> PUSH --> PS --> SW
  SW -- "click → open/focus app" --> UI
```

### Request flow in development
Angular dev server (`localhost:4200`) proxies `/api` to `localhost:8080`. The browser sees one origin, so dev needs no CORS and cookies just work. In a "production-like" local run, Spring Boot serves the built Angular bundle itself (one origin, one process).

---

## 3. Database ER diagram and schema

### ER diagram

```mermaid
erDiagram
    USERS ||--|| USER_PREFERENCES : has
    USERS ||--o{ USER_DEFAULT_REMINDERS : "default offsets"
    USERS ||--o{ TASK_CATEGORIES : owns
    USERS ||--o{ TASKS : owns
    USERS ||--o{ RECURRENCE_RULES : owns
    USERS ||--o{ PUSH_SUBSCRIPTIONS : registers
    USERS ||--o{ NOTIFICATION_LOG : receives
    TASK_CATEGORIES |o--o{ TASKS : categorises
    TASK_CATEGORIES |o--o{ RECURRENCE_RULES : "template category"
    RECURRENCE_RULES |o--o{ TASKS : "generates occurrences"
    TASKS ||--o{ TASK_REMINDERS : schedules
    TASKS ||--o{ TASK_HISTORY : records
    TASKS |o--o{ NOTIFICATION_LOG : about
    TASK_REMINDERS |o--o{ NOTIFICATION_LOG : triggers
    NOTIFICATION_LOG ||--o{ NOTIFICATION_DELIVERIES : attempts
    PUSH_SUBSCRIPTIONS ||--o{ NOTIFICATION_DELIVERIES : "sent to"
    USERS ||--o{ SYNC_MUTATIONS : "offline replays"

    USERS {
        number id PK
        varchar2 username UK
        varchar2 password_hash
        varchar2 display_name
        timestamp created_at
        timestamp updated_at
    }
    USER_PREFERENCES {
        number user_id PK,FK
        varchar2 timezone "default Asia/Kolkata"
        number briefing_enabled "0/1"
        varchar2 briefing_time "HH:MM, default 08:00"
        number briefing_days "1-7, default 3"
        number briefing_include_inbox "0/1"
        varchar2 default_priority
        number followup_enabled "0/1"
        number followup_grace_minutes "default 15"
        varchar2 date_only_policy "CARRY_FORWARD|END_OF_DAY"
        number postpone_threshold "default 3"
        number push_enabled "0/1"
        varchar2 quiet_hours_start "nullable"
        varchar2 quiet_hours_end "nullable"
        number version
        timestamp updated_at
    }
    USER_DEFAULT_REMINDERS {
        number id PK
        number user_id FK
        number offset_minutes "e.g. 30, 1440"
    }
    TASK_CATEGORIES {
        number id PK
        varchar2 public_id UK
        number user_id FK
        varchar2 name "unique per user, case-insensitive"
        varchar2 color
        varchar2 icon
        number sort_order
        number archived "0/1"
        number version
        timestamp created_at
        timestamp updated_at
    }
    RECURRENCE_RULES {
        number id PK
        varchar2 public_id UK
        number user_id FK
        varchar2 frequency "DAILY|WEEKLY|MONTHLY|YEARLY|CUSTOM"
        varchar2 rrule "RFC 5545 RRULE"
        date start_date
        varchar2 local_time "HH:MM nullable"
        varchar2 timezone
        date until_date "nullable"
        number max_count "nullable"
        varchar2 tpl_title
        clob tpl_description
        varchar2 tpl_priority
        number tpl_category_id FK
        varchar2 tpl_reminder_offsets "e.g. 30,1440"
        date generated_until
        number active "0/1"
        number version
        timestamp created_at
        timestamp updated_at
    }
    TASKS {
        number id PK
        varchar2 public_id UK "client-generated UUID"
        number user_id FK
        number category_id FK "nullable"
        number recurrence_rule_id FK "nullable"
        date occurrence_date "nullable; UK with rule"
        varchar2 title
        clob description
        clob notes
        varchar2 status "INBOX|PENDING|COMPLETED|NOT_REQUIRED|CANCELLED"
        varchar2 priority "LOW|MEDIUM|HIGH|CRITICAL, nullable for INBOX"
        date scheduled_date "local date, nullable"
        varchar2 scheduled_time "HH:MM, nullable"
        varchar2 timezone
        timestamp due_at_utc "derived from date+time+tz"
        number reschedule_count
        number postpone_count
        timestamp completed_at
        timestamp resolved_at
        varchar2 resolution_reason
        varchar2 source "MANUAL|QUICK_CAPTURE|VOICE|RECURRENCE"
        clob captured_text "raw voice/quick text"
        timestamp deleted_at "tombstone for sync"
        number version "optimistic lock"
        timestamp created_at
        timestamp updated_at
    }
    TASK_REMINDERS {
        number id PK
        number task_id FK
        varchar2 kind "PRE_DEADLINE|DEADLINE|FOLLOW_UP|CUSTOM"
        number offset_minutes "nullable"
        timestamp fire_at_utc
        varchar2 state "SCHEDULED|PROCESSING|SENT|SKIPPED|CANCELLED|FAILED"
        number attempts
        timestamp last_attempt_at
        timestamp created_at
        timestamp updated_at
    }
    TASK_HISTORY {
        number id PK
        number task_id FK
        number user_id FK
        varchar2 event_type "CREATED|UPDATED|RESCHEDULED|POSTPONED|COMPLETED|NOT_REQUIRED|CANCELLED|REOPENED|REMINDER_SENT|FOLLOWUP_ANSWERED|ORGANISED"
        date old_scheduled_date
        varchar2 old_scheduled_time
        date new_scheduled_date
        varchar2 new_scheduled_time
        varchar2 reason
        clob changes_json "field diffs, IS JSON"
        timestamp occurred_at
    }
    NOTIFICATION_LOG {
        number id PK
        number user_id FK
        number task_id FK "nullable"
        number reminder_id FK "nullable"
        varchar2 kind "BRIEFING|PRE_DEADLINE|DEADLINE|FOLLOW_UP|MISSED_DIGEST|TEST"
        varchar2 dedup_key UK
        varchar2 title
        varchar2 body
        clob payload_json
        varchar2 status "PENDING|SENT|PARTIAL|FAILED|NO_SUBSCRIPTION"
        timestamp created_at
        timestamp sent_at
        timestamp read_at
        timestamp acted_at
    }
    NOTIFICATION_DELIVERIES {
        number id PK
        number notification_id FK
        number subscription_id FK
        number attempt_no
        number http_status
        varchar2 error_message
        timestamp attempted_at
    }
    PUSH_SUBSCRIPTIONS {
        number id PK
        number user_id FK
        varchar2 endpoint UK
        varchar2 p256dh_key
        varchar2 auth_key
        varchar2 user_agent
        varchar2 device_label
        number active "0/1"
        number consecutive_failures
        timestamp last_success_at
        timestamp created_at
        timestamp revoked_at
    }
    SYNC_MUTATIONS {
        varchar2 mutation_id PK "client UUID"
        number user_id FK
        varchar2 result_status
        timestamp processed_at
    }
```

### Schema conventions (Oracle-specific)

- PKs: `NUMBER(19) GENERATED BY DEFAULT AS IDENTITY`. External IDs: `PUBLIC_ID VARCHAR2(36)` (UUID), the only IDs the API exposes for tasks and categories.
- Timestamps: `TIMESTAMP(6)` stored **in UTC** (`CREATED_AT`, `UPDATED_AT`, `DUE_AT_UTC`, …). The user's local date and time live in `SCHEDULED_DATE DATE` + `SCHEDULED_TIME VARCHAR2(5)` + `TIMEZONE VARCHAR2(64)`, so date-only tasks stay date-only and changing the timezone never corrupts them.
- Booleans: native `BOOLEAN` *(Phase 2: changed from `NUMBER(1)`. Oracle Free 23ai+ supports it, and Hibernate maps Java `boolean` to it automatically, so schema validation stays clean. The ER diagram's "0/1" notes mean true/false.)*
- Enums: `VARCHAR2(20)` + `CHECK (col IN (...))`, mapped with `@Enumerated(STRING)`.
- JSON: `CLOB CHECK (col IS JSON)`.
- `SCHEDULED_TIME` check: `REGEXP_LIKE(scheduled_time, '^([01][0-9]|2[0-3]):[0-5][0-9]$')`.
- Integrity checks: `scheduled_time IS NULL OR scheduled_date IS NOT NULL`; `status <> 'COMPLETED' OR completed_at IS NOT NULL`; `briefing_days BETWEEN 1 AND 7`.
- Optimistic locking: `VERSION NUMBER(10)` with JPA `@Version` on mutable aggregates.
- FKs: `ON DELETE CASCADE` from TASKS to TASK_REMINDERS and TASK_HISTORY. Everything else restricts.

### Indexes

| Table | Index | Purpose |
|---|---|---|
| TASKS | `(USER_ID, STATUS, SCHEDULED_DATE)` | Today / Upcoming / Inbox views |
| TASKS | `(USER_ID, STATUS, DUE_AT_UTC)` | overdue and follow-up detection |
| TASKS | `(USER_ID, UPDATED_AT)` | offline delta sync |
| TASKS | unique `(RECURRENCE_RULE_ID, OCCURRENCE_DATE)` | prevents duplicate occurrence generation |
| TASKS | `(USER_ID, UPPER(TITLE))` function-based | simple search (Oracle Text can come later) |
| TASK_REMINDERS | `(STATE, FIRE_AT_UTC)` | scheduler poll |
| TASK_HISTORY | `(TASK_ID, OCCURRED_AT)` | history timeline |
| NOTIFICATION_LOG | unique `(DEDUP_KEY)`; `(USER_ID, CREATED_AT)` | dedup; notification centre |
| TASK_CATEGORIES | unique `(USER_ID, UPPER(NAME))` | no duplicate category names |
| PUSH_SUBSCRIPTIONS | unique `(ENDPOINT)` | one row per browser subscription |

### Recurrence model
- A `RECURRENCE_RULES` row is the **series**: an RRULE plus a template.
- Each occurrence is a **real TASKS row** (`RECURRENCE_RULE_ID`, `OCCURRENCE_DATE`), so it has its own status, reminders and history. Completing one never touches the others.
- **Rolling horizon:** a nightly job, and any rule edit, materialises occurrences up to `today + 7 days` (the briefing window maxes out at 7). Further-out occurrences are *projected* on the fly for the Upcoming view and never stored.
- Editing a series offers "this occurrence only" or "this and future" (updates the template and regenerates future *untouched* PENDING occurrences). Stopping a series sets `ACTIVE = 0` and `UNTIL_DATE`.

### Reschedule vs. postpone
- **Reschedule** means any change to date or time on a scheduled task, so `RESCHEDULE_COUNT += 1`.
- **Postpone** means the new due moment is later than the old one, so `POSTPONE_COUNT += 1` as well.
- Every change writes `TASK_HISTORY(RESCHEDULED|POSTPONED)` with the old and new date and time, which gives the full scheduling history.

### Deletion
Deletion is permanent from your point of view and always needs confirmation. Internally the row becomes a tombstone (`DELETED_AT`) so other devices learn about the deletion during sync. A purge job hard-deletes tombstones after 30 days.

---

## 4. Technology and dependency list

Every item is free. Licences were checked against what I know as of this writing, and exact versions plus a licence re-check get pinned in Phase 2, when the projects are generated.

### Runtime and tooling

| Item | Licence / cost | Notes |
|---|---|---|
| Node.js (installed: v26) | MIT | |
| **Yarn**: Yarn 4 (Berry) pinned per project, `nodeLinker: node-modules` | BSD-2 | Installed globally: Yarn 1.22. `yarn set version stable` pins Yarn 4 inside the frontend folder. See [§13](#13-decisions-needing-your-input) |
| JDK (installed: 27) | GPLv2+CPE (OpenJDK/Oracle NFTC) | Code targets **Java 25 (LTS)** bytecode, so it builds on 25 or newer |
| Maven via **Maven Wrapper** (`mvnw`) | Apache-2.0 | No global Maven install needed |
| Oracle Database **Free** (23ai/26ai Free) | Oracle Free Use Terms | Free for any use. Limits: 2 CPU threads, 2 GB RAM, 12 GB user data, which is ample here. Native **arm64** image for Apple Silicon |
| Container image `gvenzl/oracle-free` (or the official `container-registry.oracle.com/database/free`) | Apache-2.0 scripts + Oracle Free DB | `-slim` variant is lighter |
| **Colima** + Docker CLI (via Homebrew) | MIT / Apache-2.0 | Free container runtime for macOS. No container runtime is installed yet |
| mkcert (optional) | BSD-3 | Local HTTPS certificates, only needed to use the app from your phone on Wi-Fi |

### Frontend (`kukdoo-koo-frontend`)

| Package | Licence | Use |
|---|---|---|
| Angular (latest stable; standalone components, signals) | MIT | Framework |
| Angular Material + CDK | MIT | UI components, theming (Material 3) |
| `@angular/service-worker` (`ng add @angular/pwa`) | MIT | App-shell caching, `SwPush` |
| `chrono-node` | MIT | Natural-language date/time parsing ("tomorrow at 3 PM", "5th January", "next Monday") |
| `dexie` | Apache-2.0 | IndexedDB wrapper (cache and outbox) |
| `date-fns` + `@date-fns/tz` | MIT | Timezone-aware formatting and calculation |
| Vitest (Angular CLI's default test runner) | MIT | Unit tests |
| `fake-indexeddb` | Apache-2.0 | IndexedDB in unit tests |
| Playwright (Phase 9, optional) | Apache-2.0 | E2E and offline/PWA tests |
| Inter font, Material Symbols (self-hosted) | OFL-1.1 / Apache-2.0 | Typography and icons, no CDN calls |

No state-management library: Angular signals and services are enough for this scale.

### Backend (`kukdoo-koo-backend`)

| Dependency | Licence | Use |
|---|---|---|
| Spring Boot (latest stable): web, validation, data-jpa, security, actuator | Apache-2.0 | Core |
| Hibernate ORM (via Spring Boot) | Apache-2.0 (7.x) | JPA |
| Oracle JDBC `ojdbc` (matching Boot's managed version) | Oracle Free Use Terms | Driver, free |
| Flyway core + `flyway-database-oracle` | Apache-2.0 (community) | SQL migrations. Fallback if Oracle support ever moves to a paid tier: Liquibase OSS (Apache-2.0) |
| `nl.martijndwars:web-push` + BouncyCastle | MIT / MIT-style | Web Push protocol + VAPID signing |
| `org.dmfs:lib-recur` | Apache-2.0 | RFC 5545 RRULE expansion (daily/weekly/monthly/yearly/custom) |
| JUnit 5, Mockito, AssertJ, Awaitility | EPL-2.0 / MIT / Apache-2.0 | Tests |
| Testcontainers + `oracle-free` module | MIT | Integration tests against a real Oracle Free |
| Spring `MockMvc` / `RestTestClient` | Apache-2.0 | API tests |

Deliberately left out: Lombok (records cover DTOs), MapStruct (hand-written mappers, few entities), NgRx, any cloud SDK.

**Push delivery cost:** Web Push goes through the browser vendor's push service (Google FCM for Chrome/Edge/Android, Mozilla for Firefox, Apple for Safari). These are free and need no account or API key. VAPID keys are generated locally.

---

## 5. API design

Base path: `/api/v1`. JSON throughout. Errors use **RFC 9457 Problem Details** (`application/problem+json`, built into Spring). Dates are `YYYY-MM-DD`, times `HH:mm`, instants ISO-8601 UTC. Every endpoint needs authentication except login and health.

### Auth
| Method | Path | Notes |
|---|---|---|
| POST | `/auth/login` | `{username, password, rememberMe}` sets a session cookie (+ remember-me cookie) |
| POST | `/auth/logout` | |
| GET | `/auth/me` | current user + preferences summary |

### Tasks
| Method | Path | Notes |
|---|---|---|
| GET | `/tasks` | Query: `view=today\|tomorrow\|upcoming\|overdue\|completed\|attention\|attention_other\|inbox\|all`, `from`, `to`, `priority` (multi), `categoryId` (multi), `status` (multi), `q` (search), `page`, `size`, `sort` |
| GET | `/tasks/{id}` | detail, including reminders and recurrence info |
| POST | `/tasks` | create. Body may include client `id` (UUID); a repeated `id` returns the existing task (idempotent) |
| PATCH | `/tasks/{id}` | partial update. `If-Match: <version>` returns **409** with the current server copy on conflict |
| DELETE | `/tasks/{id}` | permanent from your view (tombstoned for sync) |
| POST | `/tasks/{id}/complete` | |
| POST | `/tasks/{id}/not-required` | `{reason?}` |
| POST | `/tasks/{id}/cancel` | `{reason?}` |
| POST | `/tasks/{id}/reschedule` | `{date, time?, reason?}`. Recalculates reminders and writes history |
| POST | `/tasks/{id}/keep-pending` | `{nextFollowUpAt?}` ("Still pending" answer) |
| POST | `/tasks/{id}/reopen` | |
| POST | `/tasks/{id}/duplicate` | returns the new task |
| POST | `/tasks/{id}/organise` | Inbox to PENDING with `{title, date?, time?, priority, categoryId?, ...}` |
| GET | `/tasks/{id}/history` | timeline |
| GET / PUT | `/tasks/{id}/reminders` | list / replace the reminder set (`[{kind, offsetMinutes}]` or `[{kind:'CUSTOM', fireAt}]`) |

*(Phase 3)* Behaviour settled during implementation:
- `sort` is `SCHEDULE`, `PRIORITY`, `TITLE`, `NEWEST` or `RECENTLY_COMPLETED`. Search (`q`) covers title, description and notes.
- In `PATCH`, a field left out is unchanged and `null` clears it. Clearing the date clears the time.
- Closed tasks must be reopened before they can be edited or rescheduled (409 otherwise). Repeating the same closing action is not an error.
- Giving a task its first date is an update, not a reschedule. Postponing means a later day, or a later time on the same day.
- `duplicate` copies the content and schedule but starts with fresh counters, status and history.
- On the dashboard, "Upcoming" starts after tomorrow, and "Also needs attention" (`attention_other`) leaves out overdue and carried-forward tasks because other sections list them. The "Total" count leaves out Inbox items.
- Still to come from the table above: `organise` (Phase 4), `keep-pending` and `reminders` (Phase 6), `history` (Phase 8; the records are already written).

### Inbox
| Method | Path | Notes |
|---|---|---|
| POST | `/inbox` | `{id?, text, source: QUICK_CAPTURE\|VOICE}`. Saves immediately and validates nothing else |
| GET | `/inbox` | shortcut for `/tasks?view=inbox` |

### Dashboard and briefing
| Method | Path | Notes |
|---|---|---|
| GET | `/dashboard` | summary counts (total, completed, pending, overdue, inbox) + top N per section |
| GET | `/briefings/today` | today's briefing computed live |
| GET | `/briefings/{date}` | briefing for a given date |

### Categories, recurrence, preferences
| Method | Path |
|---|---|
| GET, POST | `/categories` |
| PATCH, DELETE | `/categories/{id}` (delete: tasks become uncategorised) |
| GET, POST | `/recurrences` |
| GET, PATCH | `/recurrences/{id}` (`scope=this\|future`) |
| POST | `/recurrences/{id}/stop` |
| GET | `/recurrences/{id}/occurrences?from&to` (stored + projected) |
| GET, PUT | `/preferences` |

### Notifications and push
| Method | Path | Notes |
|---|---|---|
| GET | `/push/vapid-public-key` | for `SwPush.requestSubscription` |
| POST | `/push/subscriptions` | `{endpoint, keys:{p256dh, auth}, deviceLabel}`, an upsert by endpoint |
| DELETE | `/push/subscriptions?endpoint=` | |
| POST | `/push/test` | sends a test notification |
| GET | `/notifications?unread=true` | in-app notification centre (the fallback when push fails) |
| POST | `/notifications/{id}/read` | |
| GET | `/follow-ups/pending` | tasks awaiting a status answer |

### Sync (Phase 7)
| Method | Path | Notes |
|---|---|---|
| GET | `/sync/changes?since=<cursor>` | tasks/categories changed since the cursor, tombstones included, plus a new cursor |
| POST | `/sync/mutations` | batch of `{mutationId, type, entityId, baseVersion, payload}`. Per-item result `applied \| duplicate \| conflict(serverCopy) \| rejected(problem)` |

### Example task DTO
```json
{
  "id": "6f1c2e0a-0b7e-4d6a-9a3e-2b1f6c9d8e11",
  "title": "Complete API documentation",
  "description": null,
  "notes": null,
  "status": "PENDING",
  "priority": "HIGH",
  "category": { "id": "…", "name": "Work", "color": "#2F6FED" },
  "scheduledDate": "2027-01-01",
  "scheduledTime": "15:00",
  "timezone": "Asia/Kolkata",
  "dueAt": "2027-01-01T09:30:00Z",
  "overdue": false,
  "carriedForward": false,
  "rescheduleCount": 0,
  "postponeCount": 0,
  "reminders": [{ "kind": "PRE_DEADLINE", "offsetMinutes": 30, "fireAt": "2027-01-01T09:00:00Z", "state": "SCHEDULED" }],
  "recurrence": null,
  "source": "VOICE",
  "version": 1,
  "createdAt": "2026-12-31T10:00:00Z",
  "updatedAt": "2026-12-31T10:00:00Z"
}
```

Health: `/actuator/health` only. Every other actuator endpoint stays disabled.

---

## 6. Notification architecture

### Components
- **`ReminderPlanner`** (service): every time a task is created, rescheduled or organised, it cancels the task's unsent reminders and creates new `TASK_REMINDERS` rows from the task's reminder set, or the user's defaults. The set always includes a `DEADLINE` reminder for timed tasks and a `FOLLOW_UP` at `due + grace` (default 15 min) if follow-ups are enabled.
- **`ReminderDispatcher`** (`@Scheduled(fixedDelay = 60 s)`):
  1. **Claims** due reminders atomically: `UPDATE task_reminders SET state='PROCESSING' WHERE state='SCHEDULED' AND fire_at_utc <= :now` in small batches (`SELECT … FOR UPDATE SKIP LOCKED`). Safe even if a second instance ever runs.
  2. Re-checks the task. If it's no longer PENDING or the due time changed, the reminder becomes `SKIPPED`.
  3. Inserts `NOTIFICATION_LOG` with a **dedup key**. A unique-constraint violation means the notification was already sent, so it gets skipped silently.
  4. Sends via `PushSender` to every active subscription, writing one `NOTIFICATION_DELIVERIES` row per attempt.
- **`BriefingJob`** (every minute): for each user whose local time is past `briefing_time` *today*, if no `BRIEFING:{userId}:{localDate}` log exists, it builds the briefing and pushes a short summary. The full briefing lives at `/briefing`.
- **`RecurrenceJob`** (nightly + on rule changes): materialises occurrences to the horizon.
- **`PurgeJob`** (nightly): tombstones older than 30 days, plus delivery logs older than 90 days.

### Dedup keys

| Notification | Key |
|---|---|
| Morning briefing | `BRIEFING:{userId}:{yyyy-MM-dd}` (local date) |
| Pre-deadline / deadline / custom / chosen follow-up | `REMINDER:{reminderId}` (rows are recreated on reschedule, so new IDs mean new notifications) |
| Automatic follow-up | `FOLLOWUP:{taskId}:{dueAtEpoch}`, at most **one** automatic follow-up per due time |
| Missed-while-offline digest | `DIGEST:{userId}:{yyyy-MM-ddTHH}` |

### Sequence

```mermaid
sequenceDiagram
    participant S as Scheduler (Spring)
    participant DB as Oracle
    participant P as PushSender
    participant PS as Push service (FCM/Mozilla/Apple)
    participant SW as Service Worker
    participant U as You

    S->>DB: claim due reminders (SCHEDULED → PROCESSING)
    S->>DB: re-check task still PENDING & due unchanged
    S->>DB: INSERT notification_log(dedup_key UNIQUE)
    alt duplicate key
        DB-->>S: unique violation → skip
    else new
        S->>P: send(payload) to each active subscription
        P->>PS: encrypted POST (VAPID JWT, TTL, urgency)
        PS-->>P: 201 Created / 404·410 Gone / 429 / 5xx
        P->>DB: notification_deliveries row; update subscription health
        PS-->>SW: push event (when device online)
        SW->>U: showNotification("kukdoo-koo", body, actions)
        U->>SW: click / action
        SW->>U: open or focus app at /follow-up/{taskId}
    end
```

### Failure handling
- `404` / `410 Gone`: the subscription is deactivated immediately (the browser revoked it).
- `429` / `5xx` / network error: retried with backoff (1 min, then 5 min, then 15 min), at most 3 attempts, after which the reminder is `FAILED`. The notification still shows in the **in-app notification centre**.
- No active subscription: logged as `NO_SUBSCRIPTION`. It appears in-app and the dashboard shows a "Turn on notifications" prompt.
- **Backend was down** (laptop asleep): on the next tick, reminders more than 60 min stale are not fired one by one. They become `SKIPPED` and **one** digest notification goes out ("While you were away: 3 reminders, 1 follow-up"). Follow-up questions remain available in-app under *Needs attention*.
- A briefing missed by more than 4 hours (configurable) is not pushed late. The dashboard shows it instead.
- Quiet hours (optional setting): pushes are deferred to the end of quiet hours, except Critical deadlines.

### Post-deadline follow-up flow
1. The `FOLLOW_UP` push says: *"'Complete API documentation' was scheduled for 11:00. What's its status?"*
2. Clicking opens `/follow-up/{taskId}`, a dialog with **Completed / Not required / Reschedule / Still pending**. On Chrome (desktop/Android) the notification can also carry two quick actions, "Done" and "Reschedule", which open the app with the choice pre-selected. Safari and iOS show no action buttons, so a click opens the dialog.
3. Answers call the matching task action endpoints:
   - **Completed**: sets `completed_at`, cancels remaining reminders, writes history.
   - **Not required**: optional reason.
   - **Reschedule**: new date/time, reminders re-planned, history with old and new values.
   - **Still pending**: optionally pick the next nudge (in 1 h / this evening / tomorrow morning / custom), which creates a `FOLLOW_UP` reminder. With no pick, there are no more automatic follow-ups for this due time.
4. Date-only tasks get **no** automatic follow-up under `CARRY_FORWARD`. They surface in the next morning's briefing as carried forward.

### Smart briefing (deterministic)
For each day in the window (default 3), tasks are ranked by:

```
score = priorityWeight (Critical 40, High 30, Medium 20, Low 10)
      + 25 if overdue
      + 15 if due within 24 h
      + 10 if carried forward
      +  5 × postponeCount (cap 20)
ties → earlier time first, then created_at
```
The "Important items" section lists counts for overdue, carried forward, repeatedly postponed, Critical/High in the window, and Inbox items (if enabled). The push body is a one-liner, for example *"Good morning! 3 today · 2 overdue · 3 in Inbox"*, and the full briefing renders in the app.

### Frontend role
- `NotificationPermissionService`: asks for permission **only from a user gesture** (a "Turn on reminders" button, never on page load), then subscribes via `SwPush` and posts to `/push/subscriptions`. Re-syncs the subscription on every app start, since browsers rotate them.
- While the app is open: polls `/notifications?unread` and `/follow-ups/pending` every 60 s (only while the tab is visible) to show in-app banners. No frontend timers for actual reminders.

---

## 7. Voice recognition architecture

```mermaid
flowchart LR
  MIC["🎤 Mic button<br/>(user gesture)"] --> DETECT{"SpeechRecognition<br/>available?"}
  DETECT -- yes --> SR["Web Speech API<br/>lang = en-IN (configurable)<br/>interim results shown live"]
  DETECT -- no --> FB["Fallback: focus text field +<br/>hint to use OS keyboard dictation"]
  SR --> TXT["Final transcript"]
  FB --> TXT
  TXT --> PARSE["TaskTextParser (pure TS)<br/>chrono-node + keyword rules"]
  PARSE --> FORM["Task form pre-filled<br/>(fields highlighted as 'detected')"]
  FORM --> EDIT["You review/edit"] --> SAVE["Save (confirm)"]
```

### Speech capture
- `SpeechService` wraps `window.SpeechRecognition || window.webkitSpeechRecognition` and exposes signals: `listening`, `interimText`, `finalText`, `error`.
- Language defaults to `en-IN` and can be changed in Settings. Single-utterance mode, which auto-stops after silence, plus a manual stop.
- Handles `not-allowed` (mic denied), `no-speech`, `network`, `aborted` with a friendly message.
- **Quick-capture voice** saves the transcript straight to the Inbox without parsing it (speed first). **Add Task voice** parses the transcript into the form.

### Parsing (`TaskTextParser`, no AI)
Runs fully on the device, so it also works offline. The pipeline:

1. **Strip lead-ins**: "remind me to", "I need to", "please", "don't forget to".
2. **Date/time**: `chrono-node` with a reference date in the user's timezone. Covers "tomorrow at 3 PM", "on 5th January", "next Monday", "in 2 hours", "tonight". Past dates without a year roll forward to the next occurrence.
3. **Priority**: "critical/urgent/ASAP" gives Critical, "high priority/important" gives High, "medium" gives Medium, "low priority/whenever" gives Low.
4. **Category**: "#work", "in work category", or a match against your existing category names.
5. **Recurrence**: "every day/daily", "every Monday", "weekly", "every month on the 5th", "yearly" become an RRULE.
6. **Reminder**: "remind me 30 minutes before" becomes a `PRE_DEADLINE` offset.
7. **Title**: whatever remains, cleaned and capitalised. "Complete API documentation".

Output: `{ title, date?, time?, priority?, categoryId?, recurrence?, reminders?, matchedSpans[] }`. `matchedSpans` drives the highlight chips so you can see what was detected. Tests are table-driven: about 50 phrases and their expected output, including your examples.

The same parser powers an optional "smart add" text box, so typed text like "Call Ravi tomorrow 11am" works too.

### Browser support and limitations
| Browser | Web Speech API | Notes |
|---|---|---|
| Chrome / Edge (desktop, Android) | ✅ | Audio is usually processed by **Google/Microsoft servers**, so it needs internet and isn't private-by-default. Newer Chrome versions add an on-device mode, which gets feature-detected and preferred when available |
| Safari (macOS, iOS 14.5+) | ✅ (`webkit` prefix) | Uses Apple's speech service, and Siri/Dictation may need to be enabled |
| Firefox | ❌ (not enabled by default) | Fallback UI |
| Any browser in a non-secure context | ❌ | Needs `localhost` or HTTPS |

**Fallback:** the mic button stays visible with a tooltip that says voice isn't supported and suggests the keyboard's dictation key. iOS/Android keyboards and macOS Dictation work in any text field for free, and the parser still extracts fields from the dictated text.

**MediaRecorder:** not used for now. It can record audio, but turning that into text needs a transcription engine. A free local option (whisper.cpp, MIT, or Vosk, Apache-2.0, as a local sidecar) could be added later, but it isn't in scope and won't be promised.

---

## 8. PWA and offline architecture

### Installability
- `ng add @angular/pwa`, which brings `manifest.webmanifest` + `ngsw-config.json`.
- Manifest: `name: "kukdoo-koo"`, `short_name: "kukdoo-koo"`, `display: standalone`, `start_url: /dashboard`, theme and background colours from the palette, icons at 72–512 px plus **maskable** variants and an Apple touch icon. App **shortcuts**: "Quick capture" and "Today".
- Installs on Chrome/Edge desktop and Android, and on iOS/iPadOS via Share → Add to Home Screen.

### Service worker (Angular `ngsw`)
- `assetGroups`: app shell (index, JS, CSS) **prefetched**, so the app opens with no network. Fonts and icons are lazy-cached.
- API data is **not** cached by ngsw. IndexedDB is the single offline data source, which avoids two caches disagreeing.
- Push display and notification click handling use ngsw's built-in push support (`notification.data.onActionClick` → `navigateLastFocusedOrOpen` to `/follow-up/{id}` or `/briefing`). No custom SW code is needed at first.
- Update flow: `SwUpdate` shows a "New version available, Reload" snackbar.

### Local data (Dexie / IndexedDB)
| Store | Content |
|---|---|
| `tasks` | last-known server copy of tasks (+ local pending edits merged) |
| `categories`, `preferences` | cached |
| `outbox` | queued mutations `{mutationId, type, entityId, baseVersion, payload, createdAt, attempts}` |
| `meta` | sync cursor, last sync time |
| `conflicts` | mutations the server rejected as conflicts, awaiting your choice |

### Data flow ("local-first-lite")
1. **Reads**: render immediately from IndexedDB, then refresh from the API when online (`/sync/changes?since=cursor`) and update the store. Signals re-render.
2. **Writes**: every mutation (online or offline) is applied **optimistically** to IndexedDB and appended to the `outbox`. `SyncService` flushes the outbox right away when online, so one code path covers both cases and both get tested.
3. **Flush triggers**: app start, the `online` event, after each local mutation, every 60 s while visible. Background Sync API only in Chromium, as a bonus.
4. **IDs**: new tasks get a UUID on the client, so a replayed create is a no-op on the server (`SYNC_MUTATIONS` + `PUBLIC_ID` uniqueness).

### Conflict handling
Each mutation carries `baseVersion`. On the server:
- **Version matches**: apply.
- **Version differs but the fields don't overlap** with what changed on the server since `baseVersion` (known from `TASK_HISTORY.changes_json`): auto-merge and apply.
- **Overlapping fields**, or the task is now terminal (completed or deleted on another device): return a **conflict** with the server copy. The client moves it to `conflicts` and shows a banner with a side-by-side "Keep mine / Keep server" choice per task.
- Quick-capture creates can never conflict.

### Offline limitations (stated honestly)
- The **reminders and briefing come from the backend**. With the device offline, no push arrives until it reconnects. Push services hold messages until the TTL expires (set to a few hours for reminders, so stale reminders get dropped instead of arriving late).
- With the browser **fully quit**, no notification shows on desktop.
- Voice recognition in Chrome/Safari usually needs internet (see §7).

---

## 9. Project folder structure

```
kukdoo-koo/
├── README.md
├── docs/
│   ├── architecture.md          ← this document
│   ├── requirements.md
│   ├── setup.md                 startup, build, env
│   ├── troubleshooting.md
│   └── limitations.md           (Phase 6/7: browser/device matrix)
├── compose.yaml                 Oracle Free container (Phase 2: moved to the root so `docker compose up -d`
│                                reads ./.env directly; the image's APP_USER creates KUKDOO_KOO,
│                                so no init SQL is needed)
├── .env.example / .env          shared config for compose + backend (.env is git-ignored)
├── kukdoo-koo-backend/
│   ├── pom.xml, mvnw, .mvn/
│   ├── .env.example
│   └── src/
│       ├── main/java/com/kukdookoo/
│       │   ├── KukdooKooApplication.java
│       │   ├── config/          (security, CORS, clock, scheduling, jackson)
│       │   ├── common/          (error handling → ProblemDetail, time utils, base entity)
│       │   ├── user/            (entity, repository, service, bootstrap seeder)
│       │   ├── preferences/
│       │   ├── category/
│       │   ├── task/            (controller, service, repository, dto, entity, mapper, query/spec)
│       │   ├── inbox/
│       │   ├── recurrence/
│       │   ├── history/
│       │   ├── reminder/        (planner, dispatcher job, entity, repository)
│       │   ├── notification/    (log, deliveries, push sender, VAPID, subscriptions)
│       │   ├── briefing/        (builder, ranking, job, controller)
│       │   ├── dashboard/
│       │   └── sync/
│       ├── main/resources/
│       │   ├── application.yml, application-local.yml
│       │   └── db/migration/    V1__baseline.sql, V2__…  (Flyway)
│       └── test/java/com/kukdookoo/…  (unit + @SpringBootTest/Testcontainers)
└── kukdoo-koo-frontend/
    ├── package.json, yarn.lock, .yarnrc.yml, angular.json, ngsw-config.json
    ├── proxy.conf.json          /api → localhost:8080
    ├── public/                  icons, manifest.webmanifest, brand/logo.png, favicon.png
    └── src/
        ├── environments/
        ├── styles/              (theme tokens, Material 3 theme)
        └── app/
            ├── app.config.ts, app.routes.ts
            ├── core/            (auth, http interceptors, global error handler,
            │                     config, clock, layout shell + nav, push/permission service)
            ├── data/            (models, API clients, Dexie db, repositories, sync service, outbox)
            ├── shared/          (task-item, priority-badge, quick-capture bar, mic-button,
            │                     date-time-picker, confirm-dialog, empty-state, pipes)
            ├── voice/           (speech.service, task-text-parser + spec table)
            └── features/
                ├── auth/        (login)
                ├── dashboard/
                ├── inbox/
                ├── task-views/  (one list page reused for My Tasks/Today/Upcoming/Overdue/Completed)
                ├── task-editor/ (create/edit dialog, reactive form)
                ├── task-detail/ (detail + history timeline)
                ├── follow-up/
                ├── briefing/
                ├── categories/
                └── settings/
```

Java package `com.kukdookoo` (hyphens aren't valid in Java package names). Maven `artifactId: kukdoo-koo-backend`.

### Security setup (simple, single user)
- Spring Security **form login with a session cookie** (HttpOnly, SameSite=Lax) + **remember-me** (30 days, key from env), so clicking a notification lands you in the app already logged in.
- CSRF: Spring's cookie CSRF repository, which Angular `HttpClient` handles natively (`XSRF-TOKEN` → `X-XSRF-TOKEN`).
- The first run seeds one user from env vars (`KUKDOO_ADMIN_USERNAME`, `KUKDOO_ADMIN_PASSWORD`), hashed with BCrypt. Nothing hard-coded.
- All secrets come from env or a git-ignored `.env`: DB URL/user/password, VAPID key pair + subject, remember-me key. A `.env.example` gets committed.
- CORS: off in dev (proxy). In other setups, an explicit allowlist from env.
- Only `/actuator/health` is exposed.

---

## 10. Development roadmap

Each phase ends with passing tests, updated docs, and your sign-off before the next one starts.

| Phase | Deliverables | Done when |
|---|---|---|
| **1. Architecture** (this doc) | Architecture, ER, APIs, dependencies, structure | You approve |
| **2. Project setup** | Colima + Oracle Free container, `KUKDOO_KOO` schema user; Spring Boot project (Maven Wrapper, Java 25 target) with Flyway `V1__baseline.sql` (full schema), security skeleton, health, ProblemDetail handler, Clock bean; Angular project via Yarn with Material theme, branding, shell + nav, login, proxy, centralised config/error handling; `docs/setup.md` | `yarn start` + `./mvnw spring-boot:run` → log in and see an empty branded dashboard; a Testcontainers smoke test is green |
| **3. Core task management** | Task CRUD + actions (complete, not required, cancel, reschedule, duplicate, reopen), categories, dashboard sections and summary cards, filters, search, task views, task editor (reactive form), confirm-delete, basic history writes | API + service tests, overdue/carried-forward timezone tests, component tests |
| **4. Quick-capture Inbox** | Global quick-capture bar (every major screen, keyboard shortcut `N`), Inbox page, organise-to-task flow, edit/delete, voice quick capture (raw transcript to Inbox) | Capture to saved in under 1 s; tests |
| **5. Voice task creation** | SpeechService, TaskTextParser (+ table-driven tests), review-and-save workflow, unsupported-browser fallback | Your example phrases parse correctly; fallback verified in Firefox |
| **6. Reminder engine** | ReminderPlanner, dispatcher, VAPID + PushSender, subscriptions, notification log + deliveries, dedup, retries, stale-reminder digest, briefing builder + job, follow-up dialog and actions, notification centre, settings for all of it, `limitations.md` | Scheduler/dedup/retry tests with a fixed Clock; manual push test on Chrome + Safari |
| **7. PWA and offline** | Manifest, icons, ngsw config, install prompt, update snackbar, Dexie store, outbox, sync endpoints, conflict UI | Offline capture → reconnect → synced; conflict tests (fake-indexeddb + backend) |
| **8. Recurrence and history** | Recurrence rules + RRULE UI (daily/weekly/monthly/yearly/custom), horizon job, series editing scopes, full history timeline, postponement tracking in the briefing | Recurrence tests (month-end, leap years, DST zones), independence of occurrences |
| **9. Testing and refinement** | Coverage gaps, Playwright E2E (capture, voice fallback, offline), accessibility pass (contrast, keyboard, ARIA), performance, UI polish, troubleshooting doc | Full suite green; you've used it for a few days |

### Testing strategy (across phases)
- **Backend unit**: services with a fixed `Clock` (overdue rules, briefing ranking, reschedule/postpone counting, reminder planning, recurrence expansion).
- **Backend integration**: `@SpringBootTest` + Testcontainers Oracle Free (repositories, Flyway migrations, `SKIP LOCKED` claiming, dedup unique constraint).
- **API tests**: MockMvc/RestTestClient for every endpoint, including the 401/403/409/422 paths.
- **Push**: `PushSender` behind an interface, so tests use a fake push service that returns 201/410/429/500.
- **Timezone**: Asia/Kolkata (UTC+5:30, no DST) **and** a DST zone (America/New_York, Europe/London) to prove generality, plus midnight boundaries and date-only tasks.
- **Frontend unit**: Vitest for parser, services, sync/outbox (with `fake-indexeddb`), and components.
- **E2E** (Phase 9): Playwright against a locally running stack.

---

## 11. Branding

**Concept:** a bold, determined red rooster face with a tall comb and a yellow beak, made from an image you supplied *(replaced the original geometric rooster on 2026-12-31)*. The files are transparent PNGs, `public/brand/logo.png` (512 px) and `public/favicon.png` (64 px), and the same artwork is used in light and dark mode.

**Palette (proposal; contrast gets verified to WCAG AA in Phase 2):**

| Token | Hex | Use |
|---|---|---|
| Sunrise (primary) | `#E8590C` | brand, primary buttons |
| Ink (neutral dark) | `#1F2A37` | text, dark-mode surfaces |
| Dawn cream | `#FFF8F1` | light background |
| Leaf (success) | `#12866F` | completed |
| Priority Low / Med / High / Critical | `#64748B` / `#2F6FED` / `#D97706` / `#DC2626` | priority indicators (each paired with an icon or label, never colour alone) |

**Type:** Inter (self-hosted). **Theme:** Angular Material 3 with custom tokens, light + dark.

Applied consistently on the login screen, nav header, dashboard greeting ("Good morning, {displayName} 🌅"), PWA icons (maskable rooster on Sunrise), notification icon/badge (monochrome rooster), and a loading/splash screen (rooster with a gentle comb "sunrise" animation, respecting `prefers-reduced-motion`).

---

## 12. Known limitations

These are inherent to free, browser-native, locally hosted technology. None of them are bugs.

1. **The backend must be running for reminders.** Everything runs on your laptop at first, so when it sleeps or the backend is stopped, no reminders or briefings go out. Missed items are collapsed into one digest when it comes back. True "always-on" reminders need an always-on host later (for example a free-tier VM). That's out of scope for now and would be your decision.
2. **Desktop browsers must be running** (even with no window open) to display pushes. Fully quitting Chrome, Edge or Firefox means no notifications until they restart.
3. **iOS/iPadOS:** Web Push works **only** for the PWA added to the Home Screen (iOS 16.4+), and permission must be requested from a tap. No notification action buttons.
4. **Android:** works with the app closed, but battery optimisation or Doze can delay delivery.
5. **Push needs internet** on both the backend and the device, because push services are hosted by browser vendors. Delivery is best-effort and not guaranteed.
6. **Using it from your phone** against a laptop backend needs HTTPS on the LAN (service workers and push require a secure context except on `localhost`). That means a local certificate (mkcert) trusted on the phone. Optional, and only if you want phone usage.
7. **OS Focus / Do Not Disturb** can silence notifications.
8. **Voice:** Chrome/Edge/Safari speech recognition generally sends audio to the vendor's servers and needs internet. Firefox has no support, so it gets the fallback.
9. **Offline:** you can view, capture and edit offline, but reminders that depend on offline-only edits don't exist until the edit syncs to the backend.

---

## 13. Decisions (resolved)

Resolved 2026-12-31: Yarn 4 pinned in the frontend, Colima as the container runtime, simple single-user login, git repository initialised (nothing committed). Phone/LAN HTTPS is deferred until you ask for it.

The original questions:

1. **Yarn version.** Yarn 1.22 (Classic) is installed but frozen in maintenance mode. **Recommended:** pin **Yarn 4** inside the frontend folder (`yarn set version stable`, `nodeLinker: node-modules` for Angular compatibility). You keep typing `yarn`, and nothing global changes. Alternative: stay on Yarn 1.22.
   - Note: `~/my-projects` already has a stray `yarn.lock` and `node_modules`. The frontend gets its own `yarn.lock` so Yarn doesn't treat the parent folder as the project root.
2. **Container runtime for Oracle Free.** None is installed. **Recommended:** Colima + Docker CLI via Homebrew (free, MIT). Alternatives: Podman, or Docker Desktop (free for personal use).
3. **Login.** **Recommended:** a simple single-user login (form + remember-me) as described above. Alternative: no login at all, bound to `localhost` only. Simpler, but it blocks phone access and push-click deep links on other devices later.
4. **Phone usage.** Do you want to use kukdoo-koo on your phone while the backend runs on the laptop? If so, Phase 2 adds the mkcert/LAN-HTTPS setup. If not, it's deferred.
5. **Git.** Should I `git init` the `kukdoo-koo` folder at the start of Phase 2? (I won't commit unless you ask.)

---

## 14. Resolved versions (Phase 2)

| Component | Version |
|---|---|
| Angular / Angular CLI / Angular Material | 22.3.x |
| TypeScript | 6.0 |
| Vitest | 5.x |
| Yarn | 4.19.0 (`packageManager`, `nodeLinker: node-modules`) |
| Spring Boot | 4.2.1 (Spring Security 7, Hibernate 7, Flyway with `flyway-database-oracle`) |
| Java target | 25 (built and run with JDK 27) |
| Oracle JDBC | `ojdbc17` (Boot-managed) |
| Oracle Database Free | 23.26 via `gvenzl/oracle-free:23-slim-faststart` (arm64) |
| Colima VM | 4 CPU, 6 GB RAM (dev DB + Testcontainers DB) |
| Fonts / icons | `@fontsource-variable/inter` (OFL-1.1), `material-symbols` (Apache-2.0) |
