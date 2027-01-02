import type { ChatAnswer } from '../types/chat';

import type {
    ExtensionMessage
} from '../../../src/types/messages';

import { postMessage } from './vscode';

const REQUEST_TIMEOUT = 960_000;

export function askQuestion(question: string): Promise<ChatAnswer> {
    return new Promise<ChatAnswer>((resolve, reject) => {
        const requestId = crypto.randomUUID();

        const timeout = window.setTimeout(() => {
            cleanup();

            reject(new Error('Se ha agotado el tiempo de espera de ARGUS.'));
        }, REQUEST_TIMEOUT);

        function cleanup() {

            window.clearTimeout(timeout);

            window.removeEventListener('message',handleMessage);
        }

        function handleMessage( event: MessageEvent<ExtensionMessage> ) {
            const message = event.data;

            if (!message || typeof message !== 'object' || !('requestId' in message) || message.requestId !== requestId) {
                return;
            }

            if (message.type === 'answerResult') {
                cleanup();

                const result = message.payload;

                if (!result || typeof result.answer !== 'string' || typeof result.sufficientEvidence !== 'boolean' ||
                    !Array.isArray(result.references)
                ) {
                    reject(new Error('Respuesta inválida de ARGUS.'));

                    return;
                }

                resolve(result);

            } else if (message.type === 'answerError') {

                cleanup();

                reject(
                    new Error(
                        typeof message.payload?.message === 'string'
                            ? message.payload.message
                            : 'Error inesperado de ARGUS.'
                    )
                );
            }
        }

        window.addEventListener('message', handleMessage);

        try {
            postMessage({
                type: 'askQuestion',
                requestId,
                payload: {
                    question
                }
            });

        } catch (error) {
            cleanup();

            reject(error);
        }
    });
}