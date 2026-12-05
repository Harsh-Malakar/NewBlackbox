# BlackBox website

A Vite + React site for the BlackBox virtual engine: overview, APK downloads,
the full user guide and release notes.

## Run it

```bash
cd website
pnpm install
pnpm dev          # http://localhost:5173
```

Production build:

```bash
pnpm build
pnpm preview
```

## How it is wired

- `Docs.md` and `RELEASE_NOTES.md` are imported **directly from the repository
  root** via Vite's `?raw` imports, so edits to those files show up without
  copying anything. The docs page splits the guide on `##` headings and builds
  the sidebar from them (`src/data/docs.js`).
- APK files live in `public/downloads/`. They are copied from
  `app/build/outputs/apk/debug/` when a build is available.
- Version numbers, download names, sizes and SHA-256 hashes are in
  `src/data/site.js`. Update that file after rebuilding the APKs.
- The demo GIF is `public/media/usage.gif` (copied from `assets/usage.gif`).

## Pages

| Route            | Page                                     |
| ---------------- | ---------------------------------------- |
| `/`              | Overview, features, quick start          |
| `/download`      | APK variants, install steps, build guide |
| `/docs`          | Full user guide (from `Docs.md`)         |
| `/changelog`     | Release notes (from `RELEASE_NOTES.md`)  |

## Notes

The APKs shipped here are **debug builds** intended for testing. Build a signed
release variant with your own keystore before distributing the app.
