import * as vscode from 'vscode';
import { ArgusClientError } from '../services/ArgusClient';
import type { ConnectionResult } from '../types/connection';


export function handleArgusConnectionError(error: unknown): ConnectionResult {
    console.error('ARGUS connection error:', error);

    if (error instanceof ArgusClientError) {

		if (error.type === 'CONNECTION') {
			vscode.window.showErrorMessage(
				'ARGUS: No se puede conectar con el backend. Comprueba que esté iniciado.'
			);

			return {
				status: 'disconnected',
				message: 'Backend desconectado'
			};

		} else if (error.type === 'TIMEOUT') {
			vscode.window.showWarningMessage(
				'ARGUS: Se ha agotado el tiempo de espera.'
			);
			return {
				status: 'error',
				message: 'Tiempo de espera agotado'
			};
		} else if (error.type === 'HTTP') {
			vscode.window.showErrorMessage(
				error.statusCode === 404
					? 'ARGUS: No se ha encontrado el endpoint de salud.'
					: `ARGUS: El servidor ha respondido con el código HTTP ${error.statusCode}.`
			);

			return {
				status: 'error',
				message: `Error HTTP ${error.statusCode}`
			};
		}
	}

    return {
        status: 'error',
        message: 'Error inesperado'
    };
}
