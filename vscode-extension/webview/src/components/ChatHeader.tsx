import { Plus } from 'lucide-react';

import ConnectionStatus from './ConnectionStatus';

import type { ConnectionStatus as ConnectionStatusType} from '../../../src/types/connection';

interface ChatHeaderProps {
    status: ConnectionStatusType;
    message: string;
    onCheck: () => void;
    onClear: () => void;
    isLoading: boolean;
}

export default function ChatHeader({ status, message, onCheck, onClear, isLoading}: ChatHeaderProps) {

    return (
        <header className="chat-header">
            <div className="header-title">

                <strong>ARGUS</strong>

                <button
                    type="button"
                    className="icon-button"
                    onClick={onClear}
                    disabled={isLoading}
                    title="Nueva conversación"
                    aria-label="Nueva conversación"
                >
                    <Plus size={18} />
                </button>

            </div>

            <ConnectionStatus status={status} message={message} onCheck={onCheck} />
        </header>
    );
}