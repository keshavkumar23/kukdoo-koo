# kukdoo-koo-frontend

Angular PWA for kukdoo-koo. See the [project README](../README.md) and [docs/setup.md](../docs/setup.md).

```bash
yarn install       # Yarn 4 (pinned via packageManager; Corepack resolves it)
yarn start         # http://localhost:4200, proxies /api to the backend on :8080
yarn test          # unit tests (Vitest), watch mode
yarn test:ci       # unit tests, single run
yarn build         # production build into dist/
```

Structure: `src/app/core` (auth, HTTP interceptors, error handling, config, layout shell), `shared` (reusable UI), `features/*` (one folder per screen).
