const vscode = acquireVsCodeApi();

export type WebviewMessage =
| { type: 'checkConnection' };

export function postMessage(message: WebviewMessage): void {
    vscode.postMessage(message);
}
