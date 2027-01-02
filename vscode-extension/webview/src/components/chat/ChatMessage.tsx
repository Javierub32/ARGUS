import { Eye, TriangleAlert } from 'lucide-react';

import type { ChatMessage as ChatMessageType} from '../../types/chat';

import MarkdownContent from './MarkdownContent';
import ReferenceList from './ReferenceList';

interface ChatMessageProps {
    message: ChatMessageType;
}

export default function ChatMessage({ message }: ChatMessageProps) {

    if (message.role === 'user') {
        return (
            <article className="message-user" aria-label="Tu pregunta">
                {message.content}
            </article>
        );
    }

    return (
        <article className="message-assistant">

            <div className="assistant-name">
                <span className="argus-logo" aria-hidden="true" />
                <strong>ARGUS</strong>
            </div>

            {message.sufficientEvidence === false && (
                <div className="evidence-warning">
                    <TriangleAlert size={16} />
                    Evidencia insuficiente
                </div>
            )}

            <MarkdownContent content={message.content} references={message.references ?? []} />

            <ReferenceList references={message.references ?? []}/>

        </article>
    );
}