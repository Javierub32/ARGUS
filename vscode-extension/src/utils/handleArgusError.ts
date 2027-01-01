import * as vscode from 'vscode';
import { ArgusClientError } from '../services/ArgusClient';

export function handleArgusError(error: unknown): void {
    console.error('ARGUS connection error:', error);

    if (!(error instanceof ArgusClientError)) {
        vscode.window.showErrorMessage(
            'ARGUS: Se ha producido un error inesperado.'
        );
        return;
    }

    if (error.type === 'CONNECTION') {
        vscode.window.showErrorMessage(
            'ARGUS: No se puede conectar con el backend. Comprueba que esté iniciado.'
        );
    } else if (error.type === 'TIMEOUT') {
        vscode.window.showWarningMessage(
            'ARGUS: Se ha agotado el tiempo de espera.'
        );
    } else if (error.type === 'HTTP') {
        vscode.window.showErrorMessage(
            error.statusCode === 404
                ? 'ARGUS: No se ha encontrado el endpoint de salud.'
                : `ARGUS: El servidor ha respondido con el código HTTP ${error.statusCode}.`
        );
    }
}
