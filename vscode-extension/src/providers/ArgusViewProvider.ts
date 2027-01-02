import * as vscode from 'vscode';
import { randomBytes, randomUUID } from 'node:crypto';
import type { ConnectionResult } from '../types/connection';
import type {ArgusChatService } from '../services/ArgusChatService';
import type { ExtensionMessage, OpenReferenceMessage } from '../types/messages';
import { getWorkspaceFolder } from '../utils/getWorkspaceFolder';
import { ArgusClientError } from '../services/ArgusClient';
import { isAskQuestionMessage } from '../utils/messageValidators';
import type { CodeReference } from '../types/chat';
import { openReference } from '../commands/openReference';


interface NavigationTarget {
    folder: vscode.WorkspaceFolder;
    reference: CodeReference;
}

export class ArgusViewProvider implements vscode.WebviewViewProvider {
	private readonly extensionUri: vscode.Uri;
	private readonly chatService: ArgusChatService;

	private readonly references = new Map<string, NavigationTarget>();

	public static readonly viewType = 'argus.chatView';

	private webview?: vscode.Webview;

	private isChecking = false;
	private isAnswering = false;

	constructor( extensionUri: vscode.Uri, chatService: ArgusChatService ) {
		this.extensionUri = extensionUri;
		this.chatService = chatService;
	}

    public resolveWebviewView(webviewView: vscode.WebviewView): void {

		const webview = webviewView.webview;

		this.webview = webview;

		const webviewDist = vscode.Uri.joinPath(this.extensionUri, 'dist', 'webview');

		webview.options = {
			enableScripts: true,
			localResourceRoots: [webviewDist]
		};

		const listener = webview.onDidReceiveMessage(
			(message: unknown) => this.handleMessage(message)
		);

		webviewView.onDidDispose(() => {
			listener.dispose();
			this.references.clear();
			this.webview = undefined;
		});

		webview.html = this.getHtml(webview);
	}

	private async handleMessage(message: unknown): Promise<void> {

		if (typeof message !== 'object' || message === null || !('type' in message)) {
			return;
		}

		if (message.type === 'checkConnection') {
			await this.checkConnection();

		} else if (message.type === 'prepareProject') {
			await this.prepareCurrentProject();

		} else if (message.type === 'askQuestion') {
			await this.handleQuestion(message);
		} else if (message.type === 'openReference') {
			await this.handleOpenReference(message as OpenReferenceMessage);
		}
	}


	private async checkConnection(): Promise<void> {
		if (this.isChecking) {
			return;
		}

		this.isChecking = true;

		const target = this.webview;

		try {
			const result = await vscode.commands.executeCommand<ConnectionResult>(
					'argus.checkConnection'
				);

			await this.sendMessage({
				type: 'connectionResult',
				payload: result
			}, target);

		} catch (error) {
			console.error('Error checking ARGUS connection:', error);

			await this.sendMessage({
				type: 'connectionResult',
				payload: {
					status: 'error',
					message: 'No se pudo completar la comprobación.'
				}
			}, target);

		} finally {
			this.isChecking = false;
		}
	}

	private async prepareCurrentProject(): Promise<void> {

		if (this.isAnswering) {
			return;
		}

		if (!vscode.workspace.isTrusted || vscode.env.remoteName) {
			return;
		}

		const folders = vscode.workspace.workspaceFolders;

		if (!folders || folders.length !== 1) {
			return;
		}

		const folder = folders[0];

		if (folder.uri.scheme !== 'file') {
			return;
		}

		try {

			console.log('ARGUS: Iniciando indexación.');

			await this.chatService.prepareProject(folder.uri.fsPath);

			console.log('ARGUS: Indexación completada.');

			vscode.window.showInformationMessage(
				'ARGUS: La indexación del proyecto ha terminado.'
			);

		} catch (error) {
			console.error('ARGUS: Error de indexación.', error);
		}
	}
	private async handleQuestion(message: unknown): Promise<void> {
		if (!isAskQuestionMessage(message)) {
			return;
		}

		const { requestId } = message;
		const question = message.payload.question.trim();
		const target = this.webview;

		const sendError = (text: string) =>
			this.sendMessage({
				type: 'answerError',
				requestId,
				payload: { message: text }
			}, target);

		if (this.isAnswering) {
			return sendError('Ya hay una pregunta en curso.');
		}

		if (!question) {
			return sendError('La pregunta está vacía.');
		}

		if (!vscode.workspace.isTrusted) {
			return sendError('Debes confiar en el proyecto.');
		}

		this.isAnswering = true;

		try {

			const folder = await getWorkspaceFolder();

			if (!folder) {
				return sendError('Abre o selecciona un proyecto local.');
			}

			const response = await this.chatService.answer( folder.uri.fsPath, question);

			if (target !== this.webview) {
				return;
			}

			const references = this.registerReferences(
				folder,
				response.references
			);

			await this.sendMessage({
				type: 'answerResult',
				requestId,
				payload: {
					...response,
					references
				}
			}, target);

		} catch (error) {

			console.error('Error generating ARGUS answer:', error);

			await sendError(this.getChatErrorMessage(error));

		} finally {
			this.isAnswering = false;
		}
	}

	private async handleOpenReference(message: OpenReferenceMessage): Promise<void> {
		const target = this.references.get(
			message.payload.navigationId
		);

		if (!target) {
			vscode.window.showWarningMessage(
				'ARGUS: La referencia ya no está disponible.'
			);

			return;
		}

		try {

			await openReference(target.folder, target.reference);

		} catch (error) {

			console.error('ARGUS: Error al abrir la referencia.', error);

			vscode.window.showErrorMessage(
				'ARGUS: No se pudo abrir el archivo de la referencia.'
			);
		}
	}

	private getChatErrorMessage(error: unknown): string {

		if (error instanceof ArgusClientError) {
			if (error.type === 'CONNECTION') {
				return 'No se pudo conectar con el backend de ARGUS.';

			} else if (error.type === 'TIMEOUT') {
				return 'ARGUS ha tardado demasiado en responder.';

			} else if (error.type === 'INVALID_RESPONSE') {
				return 'El backend devolvió una respuesta inválida.';

			} else if (error.type === 'HTTP') {
				if (error.statusCode === 400) {
					return 'La pregunta o el proyecto no son válidos.';
				}

				return `Error del backend de ARGUS (${error.statusCode}).`;
			}
		}

		return 'Se ha producido un error al generar la respuesta.';
	}

	private async sendMessage(message: ExtensionMessage, target = this.webview): Promise<void> {
		if (target && target === this.webview) {
			await target.postMessage(message);
		}
	}

	private registerReferences( folder: vscode.WorkspaceFolder, references: CodeReference[]): CodeReference[] {
		return references.map(reference => {
			const navigationId = randomUUID();

			this.references.set(navigationId, {
				folder,
				reference
			});

			return {
				...reference,
				navigationId
			};
		});
	}

    private getHtml(webview: vscode.Webview): string {

        const nonce = randomBytes(16).toString('base64');

        const webviewDist = vscode.Uri.joinPath(this.extensionUri,'dist','webview');

        const scriptUri = webview.asWebviewUri(
            vscode.Uri.joinPath(webviewDist, 'index.js')
        );

        const styleUri = webview.asWebviewUri(
            vscode.Uri.joinPath(webviewDist, 'index.css')
        );

        return `
            <!DOCTYPE html>
            <html lang="es">
                <head>
                    <meta charset="UTF-8">

                    <meta
                        http-equiv="Content-Security-Policy"
                        content="
                            default-src 'none';
							img-src ${webview.cspSource} data:;
                            style-src ${webview.cspSource};
                            script-src 'nonce-${nonce}';
                        "
                    >

                    <meta
                        name="viewport"
                        content="width=device-width, initial-scale=1.0"
                    >

                    <link
                        rel="stylesheet"
                        href="${styleUri}"
                    >

                    <title>ARGUS</title>
                </head>

                <body>
                    <div id="root"></div>

                    <script
                        nonce="${nonce}"
                        src="${scriptUri}"
                    ></script>
                </body>
            </html>
        `;
    }
}
