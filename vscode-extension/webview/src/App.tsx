import { useEffect, useRef } from 'react';

import ChatHeader from './components/ChatHeader';

import Chat from './components/chat/Chat';
import ChatInput from './components/chat/ChatInput';

import { useConnection } from './hooks/useConnection';
import { useChat } from './hooks/useChat';

import { postMessage } from './services/vscode';

export default function App() {
    const { connection, checkConnection } = useConnection();

    const {
        messages,
        draft,
        setDraft,
        sendMessage,
        clearChat,
        isLoading
    } = useChat();

    const preparationRequested = useRef(false);

    useEffect(() => {

        if (connection.status === 'disconnected' || connection.status === 'error') {
            preparationRequested.current = false;
            return;
        }

        if (connection.status === 'connected' && !preparationRequested.current) {
            preparationRequested.current = true;

            postMessage({
                type: 'prepareProject'
            });
        }

    }, [connection.status]);

    return (
        <main className="app">

            <ChatHeader
                status={connection.status}
                message={connection.message}
                onCheck={checkConnection}
                onClear={clearChat}
                isLoading={isLoading}
            />

            <Chat
                messages={messages}
                isLoading={isLoading}
                onSelect={setDraft}
            />

            <ChatInput
                value={draft}
                setValue={setDraft}
                onSend={sendMessage}
                disabled={isLoading}
            />

        </main>
    );
}