import { FileCode } from 'lucide-react';
import { postMessage } from '../../services/vscode';
import type { CodeReference } from '../../types/chat';

interface ReferenceListProps {
    references: CodeReference[];
}

export default function ReferenceList({ references }: ReferenceListProps) {

    if (references.length === 0) {
        return null;
    }

	function openReference(reference: CodeReference) {
        if (!reference.navigationId) {
            return;
        }

        postMessage({
            type: 'openReference',
            payload: {
                navigationId: reference.navigationId
            }
        });
    }

    return (
        <details className="reference-list">

            <summary>
                Referencias ({references.length})
            </summary>

            <ul>
                {references.map(reference => (
                    <li key={reference.referenceHitId}>
                        <button
                            type="button"
                            className="reference-item"
                            disabled={!reference.navigationId}
                            onClick={() => openReference(reference)}
                            title={reference.relativePath}
                        >
                            <FileCode size={14} />
                            <span className="reference-path">
                                {reference.relativePath}
                            </span>

                            {reference.startLine !== null && (

                                <span className="reference-lines">

                                    L{reference.startLine + 1}

                                    {reference.endLine !== null &&
                                        reference.endLine >
                                            reference.startLine + 1 &&
                                        `-${reference.endLine}`
                                    }
                                </span>
                            )}
                        </button>
                    </li>
                ))}
            </ul>

        </details>
    );
}