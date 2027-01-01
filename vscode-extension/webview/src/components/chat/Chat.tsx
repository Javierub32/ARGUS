import { useEffect, useRef } from 'react';

import type { ChatMessage as ChatMessageType } from '../../types/chat';

import ChatMessage from './ChatMessage';
import WelcomeScreen from './WelcomeScreen';

interface ChatProps {
    messages: ChatMessageType[];
    isLoading: boolean;
    onSelect: (question: string) => void;
}

export default function Chat({ messages, isLoading, onSelect }: ChatProps) {
    const endRef = useRef<HTMLDivElement>(null);

    useEffect(() => {
        endRef.current?.scrollIntoView({
            block: 'end'
        });

    }, [messages, isLoading]);

    return (
        <section className="chat" aria-label="Conversación">
            {messages.length === 0 && (
                <WelcomeScreen onSelect={onSelect} />
            )}

            <div className="message-list" role="log">

                {messages.map(message => (
                    <ChatMessage key={message.id} message={message}/>
                ))}

            </div>

			{/* Todo: Modify to create a loading message */}
            {isLoading && (
                <div className="thinking" role="status">
                    ARGUS está pensando...
                </div>
            )}

            <div ref={endRef} />

        </section>
    );
}