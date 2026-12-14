# দিনলিপি (Dinlipi)

দিনলিপি is a Bengali personal diary and notebook app, built as a Muse
Space (TypeScript web artifact). This repository holds the complete
project source of the current Space.

## Structure

- `client/` — React client. `client/src/App.tsx` mounts the app and hands
  it a Muse-backed store; the diary frontend itself lives in
  `client/src/dinlipi/original.js` and `client/src/dinlipi/original.css`
  (the original app, design unchanged), with shell/theme bridging in
  `client/src/theme.css`. `client/build.mjs` builds the client bundle.
- `server/src/` — server actions and database schema.
  `actions.ts` exposes `loadLibrary` / `saveLibrary`; `schema.ts` defines
  the library head and photos tables (Drizzle / SQLite).
- `drizzle/` — SQL migrations for the storage tables.
- `space.json` — Muse Space metadata (name, slug, runtime, entry).
- `package.json`, `bun.lock`, `bunfig.toml`, `tsconfig*.json` —
  dependencies and TypeScript/Bun configuration. Note:
  `@hatch/space-sdk` is provided by the Muse platform, so building
  outside Muse requires that SDK.
- `icon.webp` — the Space icon.
- `AGENTS.md`, `DATA-PLAN.md` — project/build notes.

## Data

User diary data (entries, notebooks, photos, tags, moods, settings, PIN
lock state) is stored separately in Muse, in the Space's database —
it is **not** included in this repository. With a PIN set, the diary
body and photos are AES-GCM sealed in the browser before saving, so only
ciphertext is stored server-side. This package contains source code and
configuration only: no diary entries, no photos, and no secrets or
credentials.

## GitHub Pages (live web version)

`docs/` holds a static GitHub Pages build of the same app, published at
https://themuhammad-personal.github.io/Dinlipi/ . It uses the same
frontend (`docs/app.js`, `docs/original.css`, `docs/theme.css`) with a
browser-local store (`docs/store.js`): on GitHub Pages there is no Muse
server, so entries save in each visitor's own browser (localStorage),
separately from the Muse Space diary. Backup export/import in the app
can move a diary between the two.
