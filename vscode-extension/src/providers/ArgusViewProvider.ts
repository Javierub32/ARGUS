import * as vscode from 'vscode';
import { randomBytes } from 'node:crypto';
import type { ConnectionResult } from '../types/connection';

export class ArgusViewProvider implements vscode.WebviewViewProvider {

    public static readonly viewType = 'argus.chatView';

	private readonly extensionUri: vscode.Uri;

    constructor(extensionUri: vscode.Uri) {
        this.extensionUri = extensionUri;
    }

    public resolveWebviewView(webviewView: vscode.WebviewView): void {

        const webview = webviewView.webview;

        const webviewDist = vscode.Uri.joinPath(this.extensionUri,'dist','webview');

        webview.options = {
            enableScripts: true,
            localResourceRoots: [webviewDist]
        };

        let isChecking = false;
        let disposed = false;

        const messageListener = webview.onDidReceiveMessage(
            async (message: unknown) => {


                if (typeof message !== 'object' || message === null || !('type' in message)) {
                    return;
                }

                if (message.type === 'checkConnection') {
                    if (isChecking) {
                        return;
                    }

                    isChecking = true;

                    try {
                        const result = await vscode.commands.executeCommand<ConnectionResult>(
                            'argus.checkConnection'
                        );

                        if (!disposed) {
                            await webview.postMessage({
                                type: 'connectionResult',
                                payload: result
                            });
                        }
                    } catch (error) {
                        console.error('Error checking ARGUS connection:', error);

                        if (!disposed) {
                            await webview.postMessage({
                                type: 'connectionResult',
                                payload: {
                                    status: 'error',
                                    message: 'No se pudo completar la comprobación'
                                }
                            });
                        }
                    } finally {
                        isChecking = false;
                    }
                }
            }
        );

        webviewView.onDidDispose(() => {
            disposed = true;
            messageListener.dispose();
        });

        webview.html = this.getHtml(webview);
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
