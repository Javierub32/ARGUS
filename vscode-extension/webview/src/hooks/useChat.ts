import { useRef, useState } from 'react';
import type { ChatMessage, ChatStatus} from '../types/chat';
import { getMockAnswer } from '../mocks/mockAnswer';

export function useChat() {
    const [messages, setMessages] = useState<ChatMessage[]>([]);
    const [draft, setDraft] = useState('');
    const [status, setStatus] = useState<ChatStatus>('idle');

    const waitingAnswer = useRef(false);

    async function sendMessage(question: string) {
        const content = question.trim();

        if (!content || waitingAnswer.current) {
            return;
        }

        waitingAnswer.current = true;

        const userMessage: ChatMessage = {
            id: crypto.randomUUID(),
            role: 'user',
            content
        };

        setMessages(previous => [...previous, userMessage]);

        setDraft('');
        setStatus('loading');

        try {
            const response = await getMockAnswer(content);

            const assistantMessage: ChatMessage = {
                id: crypto.randomUUID(),
                role: 'assistant',
                content: response.answer,
                references: response.references,
                sufficientEvidence: response.sufficientEvidence,
				messageState: 'correct'
            };

            setMessages(previous => [...previous, assistantMessage]);

            setStatus('idle');

        } catch (error) {
			setDraft(content);

			const errorText = error instanceof Error
				? error.message
				: 'Se ha producido un error inesperado.';

			const errorMessage: ChatMessage = {
				id: crypto.randomUUID(),
				role: 'assistant',
				content: errorText,
				messageState: 'error'
			};

			setMessages(previous => [...previous, errorMessage]);
        } finally {
            waitingAnswer.current = false;
        }
    }

    function clearChat() {
        if (waitingAnswer.current) {
            return;
        }

        setMessages([]);
        setDraft('');
        setStatus('idle');
    }

    return {
        messages,
        draft,
        setDraft,
        status,
        sendMessage,
        clearChat,
        isLoading: status === 'loading'
    };
}