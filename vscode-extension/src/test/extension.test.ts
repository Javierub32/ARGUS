import * as assert from 'node:assert/strict';
import * as path from 'node:path';
import { createServer } from 'node:http';
import { once } from 'node:events';
import * as vscode from 'vscode';
import { ArgusViewProvider } from '../providers/ArgusViewProvider';
import { ArgusClient, ArgusClientError } from '../services/ArgusClient';
import { ArgusChatService } from '../services/ArgusChatService';
import type { ConnectionResult } from '../types/connection';

suite('ARGUS', () => {
    test('El comando registrado devuelve un estado para React', async function () {
        this.timeout(15000);
        const result = await vscode.commands.executeCommand<ConnectionResult>('argus.checkConnection');
        assert.ok(['connected', 'disconnected', 'error'].includes(result.status));
        assert.ok(result.message);
        if (process.env.ARGUS_EXPECT_CONNECTED === '1') {
            assert.equal(result.status, 'connected');
        }
        await vscode.commands.executeCommand('argus.chatView.focus');
    });

    test('La Webview carga el bundle React y solicita la comprobación inicial', async function () {
        this.timeout(15000);
        const root = vscode.Uri.file(path.resolve(__dirname, '../..'));
        const panel = vscode.window.createWebviewPanel('argus.test', 'ARGUS test', vscode.ViewColumn.One);
        try {
            const request = new Promise<unknown>(resolve => panel.webview.onDidReceiveMessage(resolve));
            const view: vscode.WebviewView = {
                viewType: ArgusViewProvider.viewType,
                webview: panel.webview,
                onDidDispose: panel.onDidDispose,
                get visible() { return panel.visible; },
                onDidChangeVisibility: listener => panel.onDidChangeViewState(() => listener()),
                show: preserveFocus => panel.reveal(undefined, preserveFocus)
            };
            const chatService = new ArgusChatService(
                new ArgusClient('http://localhost:8081')
            );
            new ArgusViewProvider(root, chatService).resolveWebviewView(view);
            assert.match(panel.webview.html, /index\.css/);
            assert.deepEqual(await request, { type: 'checkConnection' });
        } finally {
            panel.dispose();
        }
    });

    test('El cliente distingue UP, HTTP 500, timeout y desconexión', async function () {
        this.timeout(10000);
        let mode = 200;
        const server = createServer((req, res) => {
            if (mode === 0) {
                return;
            }
            res.writeHead(req.url === '/actuator/health' ? mode : 404, { 'Content-Type': 'application/json' });
            res.end(JSON.stringify({ status: 'UP' }));
        });
        server.listen(0, '127.0.0.1');
        await once(server, 'listening');
        const address = server.address();
        assert.ok(address && typeof address !== 'string');
        const url = 'http://127.0.0.1:' + address.port;
        const client = new ArgusClient(url);
        try {
            assert.equal((await client.checkHealth()).status, 'UP');
            mode = 500;
            await assert.rejects(client.checkHealth(), { type: 'HTTP', statusCode: 500 });
            mode = 0;
            await assert.rejects(new ArgusClient(url, 100).checkHealth(), { type: 'TIMEOUT' });
        } finally {
            server.closeAllConnections();
            await new Promise<void>(resolve => server.close(() => resolve()));
        }
        await assert.rejects(client.checkHealth(), error =>
            error instanceof ArgusClientError && error.type === 'CONNECTION');
    });
});
