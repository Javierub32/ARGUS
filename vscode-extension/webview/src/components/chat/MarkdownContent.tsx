import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';

import type { CodeReference } from '../../types/chat';
import { postMessage } from '../../services/vscode';

interface MarkdownContentProps {
    content: string;
    references: CodeReference[];
}

export default function MarkdownContent({content, references}: MarkdownContentProps) {

    const referencesById = new Map<string, CodeReference>(
        references.map(reference => [
            reference.referenceHitId,
            reference
        ])
    );

    const contentWithLinks = content.replace(
        /\[(H[1-9]\d*)\]/g,
        (citation, id: string) => {
            const reference = referencesById.get(id);

            if (!reference) {
                return citation;
            }

            const fileName =
                reference.relativePath.split(/[\\/]/).pop()
                ?? reference.relativePath;

            return `[${fileName}](#argus-reference-${id})`;
        }
    );

    return (
        <div className="markdown-content">
            <ReactMarkdown
                remarkPlugins={[remarkGfm]}
                skipHtml
                disallowedElements={['img']}
                unwrapDisallowed
                components={{
                    a: ({ href, children }) => {
                        const citationId = href?.match(
                            /^#argus-reference-(H[1-9]\d*)$/
                        )?.[1];

                        const reference = citationId ? referencesById.get(citationId) : undefined;

                        const navigationId = reference?.navigationId;

                        if (!navigationId) {
                            return <span>{children}</span>;
                        }

                        return (
                            <button
                                type="button"
                                className="inline-reference"
                                onClick={() => {
                                    postMessage({
                                        type: 'openReference',
                                        payload: { navigationId }
                                    });
                                }}
                            >
                                {children}
                            </button>
                        );
                    }
                }}
            >
                {contentWithLinks}
            </ReactMarkdown>
        </div>
    );
}