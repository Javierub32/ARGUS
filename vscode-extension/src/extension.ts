import * as vscode from 'vscode';
import { ArgusClient } from './services/ArgusClient';
import { showWorkspace } from './commands/showWorkspace';
import { checkConnection } from './commands/checkConnection';
import { ArgusViewProvider } from './providers/ArgusViewProvider';
import { ArgusChatService } from './services/ArgusChatService';

export function activate(context: vscode.ExtensionContext) {
    const client = new ArgusClient('http://localhost:8081');
	const chatService = new ArgusChatService(client);
	const provider = new ArgusViewProvider(
		context.extensionUri,
		chatService
	);

    const showWorkspaceCommand = vscode.commands.registerCommand(
        'argus.showWorkspace',
        () => showWorkspace()
    );

    const checkConnectionCommand = vscode.commands.registerCommand(
        'argus.checkConnection',
        () => checkConnection(client)
    );

    const chatView = vscode.window.registerWebviewViewProvider(
        ArgusViewProvider.viewType,
        provider
    );

    context.subscriptions.push(
        showWorkspaceCommand,
        checkConnectionCommand,
        chatView
    );
}

export function deactivate() {}
