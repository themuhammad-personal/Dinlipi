import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { readdirSync, readFileSync, writeFileSync } from 'node:fs'
import { createHash } from 'node:crypto'
import { relative, join } from 'node:path'

// https://vite.dev/config/
export default defineConfig(async ({ mode }) => {
  const plugins = [react(), tailwindcss()];
  try {
    // @ts-expect-error Optional preview plugin does not ship type declarations.
    const m = await import('./.vite-source-tags.js');
    plugins.push(m.sourceTags());
  } catch { /* A standalone source checkout can build without the preview plugin. */ }

  const env = loadEnv(mode, process.cwd(), ['VITE_', 'NEXT_PUBLIC_']);
  const processEnvDefines: Record<string, string> = {};
  for (const [key, value] of Object.entries(env)) {
    processEnvDefines[`process.env.${key}`] = JSON.stringify(value);
  }

  return {
    base: './',
    // Keep the stable React runtime cacheable across journal updates.
    build: { rollupOptions: { output: { manualChunks: { react: ['react', 'react-dom/client'] } } } },
    plugins: [...plugins, {
      name: 'dinlipi-offline',
      apply: 'build' as const,
      // Do not ship preview analytics in a private diary. Keep the local
      // element picker usable without any network-dependent recording code.
      transformIndexHtml(html: string) {
        return html.replace(/<script data-arena-(?:recording|views)[^>]*>[\s\S]*?<\/script>/g, '')
      },
      closeBundle() {
        const files = readdirSync('dist', { recursive: true, withFileTypes: true })
          .filter(f => f.isFile() && !f.name.startsWith('.') && f.name !== 'sw.js' && f.name !== 'files.json')
          .map(f => relative('dist', join(f.parentPath, f.name)).replaceAll('\\', '/'))
          .sort()
        const worker = readFileSync('src/offline-worker.js', 'utf8')
        const hash = createHash('sha256').update(worker)
        for (const path of files) hash.update(path).update(readFileSync(`dist/${path}`))
        const version = hash.digest('hex').slice(0, 16)
        files.push('files.json', 'sw.js')
        writeFileSync('dist/files.json', JSON.stringify(files))
        writeFileSync('dist/sw.js', `const VERSION='${version}', FILES=${JSON.stringify(files)};\n${worker}`)
      },
    }],
    envPrefix: ['VITE_', 'NEXT_PUBLIC_'],
    define: processEnvDefines,
  };
})
