import type {
    ConnectionStatus as ConnectionStatusType
} from '../../../src/types/connection';

interface ConnectionStatusProps {
    status: ConnectionStatusType;
    message: string;
    onCheck: () => void;
}

export default function ConnectionStatus({status, message, onCheck}: ConnectionStatusProps) {

    const isChecking = status === 'checking';

    return (
        <section>
            <div
                className="connection-status"
                data-status={status}
                role="status"
                aria-live="polite"
            >
                <span className="status-dot" aria-hidden="true"/>

                <span>{message}</span>
            </div>

            <button type="button" disabled={isChecking} onClick={onCheck}>
                {isChecking ? 'Comprobando...' : 'Comprobar conexión'}
            </button>
        </section>
    );
}
