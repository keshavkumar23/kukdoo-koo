# kukdoo-koo: Requirements (source brief)

This is the original brief, kept as the reference for every phase. If it conflicts with [architecture.md](architecture.md), the architecture doc records the decision that was made.

## Product identity and branding

- Name **kukdoo-koo** everywhere: app, `kukdoo-koo-frontend`, `kukdoo-koo-backend`, schema `KUKDOO_KOO`, PWA name, notification title.
- Tagline: *Your personal productivity companion. Never miss a thing!*
- Friendly, modern, minimal. A personal companion, not a corporate tool.
- Logo inspired by a rooster/cuckoo morning call (waking up, reminders, staying on track).
- Clean, professional palette with a distinctive identity, used consistently on the login, dashboard, navigation, PWA icons, notifications and loading screen.
- Usability and readability come before decoration.

## 1. Overview
Personal (not SaaS) productivity assistant: instant capture (typed or voice), organise by date, time, priority and category, an Inbox for later organising, morning briefings, pre-deadline reminders, post-deadline follow-ups, and tracking of completed, cancelled, postponed and pending work.

## 2. Stack
- Frontend: latest stable Angular, TypeScript, Angular Material (or another free UI library), responsive, PWA, Service Worker.
- Backend: Java, Spring Boot, Spring Data JPA, Maven, REST, Spring Security.
- DB: Oracle Database Free, Hibernate/JPA.
- **Everything free**: no paid APIs, AI, speech-to-text, notification services, hosting, UI libraries, databases or subscriptions. Verify licences. Runs locally at first.
- Package manager: **Yarn** (added in a follow-up instruction).

## 3. Task creation
- Manual: title (mandatory for organised tasks), description, date, time, priority (Low/Medium/High/Critical), category, reminders, recurrence, notes.
- Voice: mic button, then listen, transcribe, show the text, extract fields, populate the form, let the user edit, and save on confirmation. Example: "Remind me to complete API documentation tomorrow at 3 PM with high priority" gives title, date, time and priority. Use the browser Web Speech API with a graceful fallback. MediaRecorder may capture audio, but don't promise transcription without a free engine.

## 4. Quick-capture Inbox
Quick text or voice capture that saves straight to the Inbox, with no date, time or priority required. Inbox items can be edited, deleted, and converted into scheduled tasks later. Quick capture is reachable from the dashboard and the other major screens, and should take as little time as possible.

## 5. Dashboard
Sections: Today, Tomorrow, Upcoming, Overdue, Inbox, Completed, Requiring Attention. Summary cards: total, completed, pending, overdue, inbox. Filters: date range, priority, category, status. Search.

## 6. Smart daily briefing
Sent at a configurable time (default 08:00) and covering the next 3 days by default. Highlights today's important tasks, upcoming deadlines, overdue tasks, tasks carried forward, high-priority work, repeatedly postponed tasks and unorganised Inbox items. Configurable: time, number of days, on/off, include Inbox. Rule-based (no AI). No duplicate morning notifications.

## 7. Reminder and notification engine
Morning briefing, pre-deadline reminders, deadline notifications, post-deadline follow-ups and rescheduled-task reminders. Uses the Notification API, Angular Service Worker, Web Push (VAPID) and the Spring scheduler. Must work as reliably as possible with the app closed, so it can't rely only on frontend timers. Handle permissions, track delivery attempts, prevent duplicates, handle failed pushes gracefully, and document browser and device limits.

## 8. Post-deadline follow-up
"Your task 'X' was scheduled for 11 AM. What is its current status?" The answers:
- **Completed**: record the timestamp and stop reminders.
- **Not Required**: optional reason, timestamp.
- **Reschedule**: new date and time, reminders recalculated, history kept.
- **Still Pending**: stays pending, with an optional further reminder.

No repeated nagging. Date-only tasks are not overdue at midnight unless the deadline policy says so.

## 9. Task management
Create, edit, delete (with confirmation), view, complete, mark not required, reschedule, duplicate, search, filter, history. Statuses: INBOX, PENDING, COMPLETED, NOT_REQUIRED, CANCELLED. **Overdue is calculated, not a status.**

## 10. Recurring tasks
Daily, weekly, monthly, yearly and custom. Each occurrence is tracked independently, so completing one doesn't complete future ones.

## 11. History and accountability
Log created, updated, rescheduled, reminder triggered, completed, not required and postponed events, with timestamps. Track the reschedule count, previous dates, completion date and cancellation reasons, and feed repeatedly postponed tasks into the briefing.

## 12. PWA and offline
Installable on desktop and mobile, with a manifest, icons, standalone display mode and a mobile-first layout. Offline: open the app, view tasks already loaded, capture tasks, queue changes in IndexedDB, sync when back online, and handle conflicts. Don't claim notifications work reliably offline or when the browser is fully stopped.

## 13. Database
Normalised Oracle schema with USERS, TASKS, TASK_CATEGORIES, TASK_REMINDERS, TASK_HISTORY, NOTIFICATION_LOG, USER_PREFERENCES, RECURRENCE_RULES and PUSH_SUBSCRIPTIONS. Needs PKs, FKs, indexes, constraints and timestamps. Ready for multiple users later but simple for now. ER diagram before implementation.

## 14. UI/UX
Inspired by Todoist, TickTick and Google Tasks. Nav: Dashboard, Inbox, My Tasks, Today, Upcoming, Overdue, Completed, Categories, Settings. Quick capture, a prominent Add Task button, a mic button, priority, date/time and reminder indicators, a clear status, responsive layouts.

## 15. Settings
Briefing time and days, timezone (default Asia/Kolkata), default reminder intervals, follow-up behaviour, notification preferences, default priority, categories, recurring-task preferences.

## 16. Architecture and code quality
Frontend: feature-based structure, reusable components, API services, reactive forms, central error handling, loading states, central config. Backend: controller, service, repository, DTO and entity layers, validation, a global exception handler and logging. No business logic in controllers.

## 17. Security
Secured APIs, no sensitive endpoints exposed, no hard-coded credentials, environment-based config, proper CORS, simple auth.

## 18. Testing
Backend unit and integration tests, frontend unit tests, API tests, reminder scheduling, notification dedup, recurrence, offline sync, and date/time and timezone tests.

## 19. Local dev
Runs locally. Provide DB scripts, config, env examples, and startup, build and troubleshooting docs. Free deployment only later, if needed.

## 20. Phases
1. Architecture and planning, then wait for approval
2. Project setup
3. Core task management
4. Inbox
5. Voice
6. Reminder engine
7. PWA and offline
8. Recurrence and history
9. Testing and refinement

## 21. Working rules
Understand everything first, plan before coding, verify free dependencies, explain browser limitations, avoid unneeded complexity, stay extensible, keep docs current, don't skip tests, one phase at a time, get approval before implementing, and never silently change the stack.
