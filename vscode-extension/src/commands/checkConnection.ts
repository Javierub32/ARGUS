import * as vscode from 'vscode';
import type { ArgusClient } from '../services/ArgusClient';
import { handleArgusError } from '../utils/handleArgusError';

export async function checkConnection(client: ArgusClient): Promise<void> {
    if (vscode.env.remoteName) {
        vscode.window.showWarningMessage(
            'ARGUS solo admite entornos locales por el momento.'
        );
        return;
    }

    try {
        const health = await vscode.window.withProgress(
            {
                location: vscode.ProgressLocation.Notification,
                title: 'ARGUS: Comprobando conexión...',
                cancellable: false
            },
            () => client.checkHealth()
        );

        if (health.status === 'UP') {
            vscode.window.showInformationMessage(
                'ARGUS: Conexión establecida correctamente.'
            );
        } else {
            vscode.window.showWarningMessage(
                `ARGUS: Estado del backend: ${health.status}`
            );
        }
    } catch (error) {
        handleArgusError(error);
    }
}
