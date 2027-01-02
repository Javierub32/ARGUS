import * as vscode from 'vscode';
import type { ArgusClient } from '../services/ArgusClient';
import { handleArgusConnectionError } from '../utils/handleArgusConectionError';
import type { ConnectionResult } from '../types/connection';

export async function checkConnection(client: ArgusClient): Promise<ConnectionResult> {
    if (vscode.env.remoteName) {
        vscode.window.showWarningMessage(
            'ARGUS solo admite entornos locales por el momento.'
        );
        return {
            status: 'error',
            message: 'Entorno remoto no compatible'
        };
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
			return {
                status: 'connected',
                message: 'Backend conectado'
            };
		}

        vscode.window.showWarningMessage(
            `ARGUS: Estado del backend: ${health.status}`
        );

        return {
            status: 'error',
            message: `Estado del backend: ${health.status}`
        };
    } catch (error) {
        return handleArgusConnectionError(error);
    }
}
