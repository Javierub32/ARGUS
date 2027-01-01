import { RefreshCw } from 'lucide-react';

import type {
    ConnectionStatus as ConnectionStatusType
} from '../../../src/types/connection';

interface ConnectionStatusProps {
    status: ConnectionStatusType;
    message: string;
    onCheck: () => void;
}

export default function ConnectionStatus({status, message, onCheck }: ConnectionStatusProps) {
    const checking = status === 'checking';

    return (
        <div className="connection-status" data-status={status}>

            <span className="status-dot" aria-hidden="true" />


            <span className="connection-message" role="status">
                {message}
            </span>

            <button
                type="button"
                className="icon-button"
                onClick={onCheck}
                disabled={checking}
                title="Comprobar conexión"
                aria-label="Comprobar conexión"
            >
                <RefreshCw size={15} />
            </button>

        </div>
    );
}