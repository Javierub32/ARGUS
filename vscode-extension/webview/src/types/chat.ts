import type {
    CodeReference
} from '../../../src/types/chat';

export type {
    CodeReference,
    ChatAnswer
} from '../../../src/types/chat';

export type MessageRole = 'user' | 'assistant';

export type MessageState = 'correct' | 'error';

export type ChatStatus = 'idle' | 'loading';

export interface ChatMessage {
    id: string;
    role: MessageRole;
    content: string;
    references?: CodeReference[];
    sufficientEvidence?: boolean;
    messageState?: MessageState;
}