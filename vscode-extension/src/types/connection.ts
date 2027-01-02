export type ConnectionStatus =
    | 'idle'
    | 'checking'
    | 'connected'
    | 'disconnected'
    | 'error';

export interface ConnectionResult {
    status: 'connected' | 'disconnected' | 'error';
    message: string;
}