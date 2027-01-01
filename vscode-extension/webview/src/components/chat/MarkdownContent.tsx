import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';

interface MarkdownContentProps {
    content: string;
}

export default function MarkdownContent({
    content
}: MarkdownContentProps) {

    return (
        <div className="markdown-content">

            <ReactMarkdown
                remarkPlugins={[remarkGfm]}
                skipHtml
                disallowedElements={['img', 'a']}
                unwrapDisallowed
            >
                {content}
            </ReactMarkdown>

        </div>
    );
}