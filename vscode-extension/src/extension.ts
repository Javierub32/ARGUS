import * as vscode from 'vscode';
import { ArgusClient } from './services/ArgusClient';
import { showWorkspace } from './commands/showWorkspace';
import { checkConnection } from './commands/checkConnection';

export function activate(context: vscode.ExtensionContext) {
    const client = new ArgusClient('http://localhost:8081');

    const showWorkspaceCommand = vscode.commands.registerCommand(
        'argus.showWorkspace',
        () => showWorkspace()
    );

    const checkConnectionCommand = vscode.commands.registerCommand(
        'argus.checkConnection',
        () => checkConnection(client)
    );

    context.subscriptions.push(
        showWorkspaceCommand,
        checkConnectionCommand
    );
}

export function deactivate() {}
