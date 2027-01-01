import { FileCode } from 'lucide-react';

import type { CodeReference } from '../../types/chat';

interface ReferenceListProps {
    references: CodeReference[];
}

export default function ReferenceList({ references }: ReferenceListProps) {

    if (references.length === 0) {
        return null;
    }

    return (
        <details className="reference-list">

            <summary>
                Referencias ({references.length})
            </summary>

            <ul>
                {references.map(reference => (
                    <li key={reference.referenceHitId} className="reference-item">
                        <FileCode size={14} />

                        <span className="reference-path" title={reference.relativePath}>
                            {reference.relativePath}
                        </span>

                        {reference.startLine !== null && (
                            <span className="reference-lines">

                                L{reference.startLine}

                                {reference.endLine !== null &&
                                    reference.endLine !== reference.startLine &&
                                    `-${reference.endLine}`
                                }

                            </span>
                        )}

                    </li>

                ))}

            </ul>

        </details>
    );
}