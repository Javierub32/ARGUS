import type { AskQuestionMessage } from '../types/messages';

export function isAskQuestionMessage(
    message: unknown
): message is AskQuestionMessage {

    return (
        typeof message === 'object' &&
        message !== null &&
        'type' in message &&
        message.type === 'askQuestion' &&
        'requestId' in message &&
        typeof message.requestId === 'string' &&
        message.requestId.length > 0 &&
        'payload' in message &&
        typeof message.payload === 'object' &&
        message.payload !== null &&
        'question' in message.payload &&
        typeof message.payload.question === 'string'
    );
}