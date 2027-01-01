import ConnectionStatus from './components/ConnectionStatus';
import { useConnection } from './hooks/useConnection';

export default function App() {
    const { connection, checkConnection } = useConnection();
    return (
        <main>
            <h1>ARGUS</h1>
            <p>Tu asistente local para comprender y explorar código.</p>
            <ConnectionStatus
                status={connection.status}
                message={connection.message}
                onCheck={checkConnection}
            />
        </main>
    );
}
