import { useCallback, useEffect, useRef, useState } from 'react';

import type { ConnectionStatus, ConnectionResult} from '../../../src/types/connection';

import { postMessage } from '../services/vscode';

interface ConnectionState {
    status: ConnectionStatus;
    message: string;
}

interface ConnectionResultMessage {
    type: 'connectionResult';
    payload: ConnectionResult;
}

export function useConnection() {

    const [connection, setConnection] = useState<ConnectionState>({
        status: 'idle',
        message: 'Sin comprobar'
    });

    const isChecking = useRef(false);

    const checkConnection = useCallback(() => {

        if (isChecking.current) {
            return;
        }

        isChecking.current = true;

        setConnection({
            status: 'checking',
            message: 'Comprobando conexión...'
        });

        postMessage({
            type: 'checkConnection'
        });

    }, []);

    useEffect(() => {

        function handleMessage(event: MessageEvent<ConnectionResultMessage>) {
            const message = event.data;

            if (message?.type !== 'connectionResult') {
                return;
            }

            const result = message.payload;
            isChecking.current = false;


            if (!result || typeof result.message !== 'string' || !['connected', 'disconnected', 'error'].includes(result.status)) {
                setConnection({ status: 'error', message: 'Respuesta de conexión inválida' });
                return;
            }

            setConnection({
                status: result.status,
                message: result.message
            });
        }

        window.addEventListener('message', handleMessage);

        checkConnection();

        return () => {
            window.removeEventListener('message', handleMessage);
        };

    }, [checkConnection]);

    return {
        connection,
        checkConnection,
        isChecking: connection.status === 'checking'
    };
}
