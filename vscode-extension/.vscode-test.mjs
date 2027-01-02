import { defineConfig } from '@vscode/test-cli';

const executable = process.env.VSCODE_EXECUTABLE_PATH;

export default defineConfig({
    files: 'out/test/**/*.test.js',
    useInstallation: executable ? { fromPath: executable } : undefined,
    launchArgs: ['--disable-extensions', '--skip-welcome']
});
