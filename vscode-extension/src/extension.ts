import * as vscode from 'vscode';

export function activate(context: vscode.ExtensionContext) {
    const disposable = vscode.commands.registerCommand(
        'argus.showWorkspace',
        async () => {
            const folders = vscode.workspace.workspaceFolders;

            if (!folders || folders.length === 0) {
                vscode.window.showWarningMessage(
                    'ARGUS: No hay ningún proyecto abierto.'
                );
                return;
            }

            const folder = folders.length === 1
                ? folders[0]
                : await vscode.window.showWorkspaceFolderPick({
                    placeHolder: 'Selecciona el proyecto que quieres analizar con ARGUS'
                });

            if (!folder) {
                return;
            }

            if (folder.uri.scheme !== 'file' || vscode.env.remoteName) {
                vscode.window.showWarningMessage(
                    'ARGUS solo admite proyectos locales por el momento.'
                );
                return;
            }

            const projectName = folder.name;
            const projectRoot = folder.uri.fsPath;

            vscode.window.showInformationMessage(
                `Proyecto: ${projectName} | Ruta: ${projectRoot}`
            );
        }
    );

    context.subscriptions.push(disposable);
}

export function deactivate() {}