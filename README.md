# kukdoo-koo

> Your personal productivity companion. Never miss a thing!

A personal task manager and smart reminder app: capture anything instantly (typing or voice), organise it later, get a morning briefing, reminders and post-deadline follow-ups.

| Part | Tech | Folder |
|---|---|---|
| Frontend | Angular + Angular Material, PWA, IndexedDB | `kukdoo-koo-frontend/` (Yarn) |
| Backend | Java, Spring Boot, Spring Data JPA, Maven Wrapper | `kukdoo-koo-backend/` |
| Database | Oracle Database Free, schema `KUKDOO_KOO` | `compose.yaml` + Flyway migrations in the backend |

## Status

- ✅ Phase 1: Architecture and planning
- ✅ Phase 2: Project setup: Oracle Free container, Spring Boot API with Flyway schema and single-user login, Angular app with branding, navigation shell, login and dashboard
- ✅ **Phase 3: Core task management**: create, edit, complete, reschedule, duplicate and delete tasks, categories, dashboard, task views, filters, search and history records
- ⏭️ Phase 4: Quick-capture Inbox

Quick start: see [docs/setup.md](docs/setup.md).

## Documentation

- [docs/architecture.md](docs/architecture.md): architecture, diagrams, ER model, APIs, notification, voice and PWA/offline design, folder structure, roadmap
- [docs/requirements.md](docs/requirements.md): the original requirements and branding brief
- [docs/setup.md](docs/setup.md): prerequisites, configuration, start, test, build
- [docs/troubleshooting.md](docs/troubleshooting.md)
