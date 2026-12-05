import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const root = path.dirname(fileURLToPath(import.meta.url))
const repoRoot = path.resolve(root, '..')

export default defineConfig({
  plugins: [react()],
  server: {
    host: true,
    fs: {
      // Docs.md and RELEASE_NOTES.md live in the repository root.
      allow: [root, repoRoot],
    },
  },
  preview: {
    host: true,
  },
})
