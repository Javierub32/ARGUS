import * as vscode from 'vscode';
import { getWorkspaceFolder } from '../utils/getWorkspaceFolder';

export async function showWorkspace(): Promise<void> {
    const folder = await getWorkspaceFolder();

    if (!folder) {
        return;
    }

    const projectName = folder.name;
    const projectRoot = folder.uri.fsPath;

    vscode.window.showInformationMessage(
        `Proyecto: ${projectName} | Ruta: ${projectRoot}`
    );
}
