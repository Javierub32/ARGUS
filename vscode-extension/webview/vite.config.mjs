import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import { fileURLToPath } from 'node:url';

const resolvePath = (path) => fileURLToPath(new URL(path, import.meta.url));

export default defineConfig({
    root: resolvePath('./'),
    plugins: [react()],
    base: './',
    define: { 'process.env.NODE_ENV': JSON.stringify('production') },
    build: {
        outDir: resolvePath('../dist/webview'),
        emptyOutDir: true,
        sourcemap: true,
        cssCodeSplit: false,
        lib: {
            entry: resolvePath('./src/main.tsx'),
            name: 'ArgusWebview',
            formats: ['iife'],
            fileName: () => 'index.js',
            cssFileName: 'index'
        }
    }
});
