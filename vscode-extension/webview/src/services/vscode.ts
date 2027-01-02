import type { WebviewMessage } from '../../../src/types/messages';

const vscode = acquireVsCodeApi();

export function postMessage(message: WebviewMessage): void {
    vscode.postMessage(message);
}