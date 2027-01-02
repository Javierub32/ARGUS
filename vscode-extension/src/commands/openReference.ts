import * as vscode from 'vscode';

import * as path from 'node:path';

import { realpath, stat } from 'node:fs/promises';

import type { CodeReference } from '../types/chat';

export async function openReference( folder: vscode.WorkspaceFolder, reference: CodeReference): Promise<void> {

    if (!vscode.workspace.isTrusted || vscode.env.remoteName || folder.uri.scheme !== 'file') {
        throw new Error('El proyecto no es compatible.');
    }

    const isOpen = vscode.workspace.workspaceFolders?.some(
        current => current.uri.toString() === folder.uri.toString()
    );

    if (!isOpen) {
        throw new Error('El proyecto ya no está abierto.');
    }

    if ( !reference.relativePath || path.isAbsolute(reference.relativePath)) {
        throw new Error('La ruta de la referencia no es válida.');
    }

    const root = await realpath(folder.uri.fsPath);

    const filePath = await realpath(
        path.resolve(root, reference.relativePath)
    );

    const relative = path.relative(root, filePath);

    if (relative === '..' || relative.startsWith(`..${path.sep}`) || path.isAbsolute(relative)) {
        throw new Error('El archivo está fuera del proyecto.');
    }

    const fileInfo = await stat(filePath);

    if (!fileInfo.isFile()) {
        throw new Error('La referencia no apunta a un archivo.');
    }

    const uri = vscode.Uri.file(filePath);

    const document = await vscode.workspace.openTextDocument(uri);

    const editor = await vscode.window.showTextDocument(
        document,
        {
            preview: true,
            preserveFocus: false
        }
    );

    if (reference.startLine === null) {
        return;
    }

    const firstLine = reference.startLine;

    const lastLine = reference.endLine !== null
        ? reference.endLine - 1
        : firstLine;

    if (
        !Number.isInteger(firstLine) ||
        !Number.isInteger(lastLine) ||
        firstLine < 0 ||
        lastLine < firstLine ||
        lastLine >= document.lineCount
    ) {

        vscode.window.showWarningMessage(
            'ARGUS: El fragmento ya no coincide con el archivo.'
        );

        return;
    }

    const start = document.lineAt(firstLine).range.start;

    const end = document.lineAt(lastLine).range.end;

    const range = new vscode.Range(start, end);

	editor.selection = new vscode.Selection(start, start);

	const highlight = vscode.window.createTextEditorDecorationType({
		isWholeLine: true,
		backgroundColor: new vscode.ThemeColor(
			'editor.wordHighlightBackground'
		)
	});

	editor.setDecorations(highlight, [range]);
	editor.revealRange(
		range,
		vscode.TextEditorRevealType.InCenter
	);

	// Quita el resaltado al cabo de un momento.
	setTimeout(() => highlight.dispose(), 1500);
}